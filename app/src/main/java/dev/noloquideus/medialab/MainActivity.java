package dev.noloquideus.medialab;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import com.arthenica.ffmpegkit.FFmpegKit;
import com.arthenica.ffmpegkit.FFprobeKit;
import com.arthenica.ffmpegkit.ReturnCode;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int PICK = 1, SAVE = 2, FOLDER = 3;
    private static final int BG = Color.rgb(10, 10, 10), PANEL = Color.rgb(28, 28, 28);
    private static final int WHITE = Color.rgb(242, 242, 242), MUTED = Color.rgb(160, 160, 160), RED = Color.rgb(255, 53, 56);
    private static final String[] TOOLS = {"Compress", "Convert", "Trim", "Merge", "Extract", "Metadata", "Resize", "Remove EXIF", "Batch"};
    private static final String[] GLYPHS = {"↘", "⟳", "✂", "⌃", "≋", "◇", "▧", "⬡", "☷"};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ArrayList<Uri> selected = new ArrayList<>();
    private String tool;
    private LinearLayout root;
    private TextView selectedLabel, status;
    private Spinner formatSpinner;
    private EditText startField, endField, widthField;
    private Button runButton;
    private File pendingFile;
    private ArrayList<File> batchFiles;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        showHome();
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private GradientDrawable box(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private void screen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(28), dp(18), dp(32));
        scroll.addView(root);
        setContentView(scroll);
    }
    private void gap(int h) { View v = new View(this); root.addView(v, new LinearLayout.LayoutParams(1, dp(h))); }
    private LinearLayout.LayoutParams full(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top); return p;
    }
    private void showHome() {
        tool = null; selected.clear(); screen();
        TextView micro = text("M E D I A  /  L A B", 11, RED, true);
        root.addView(micro);
        gap(24);
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL); hero.setPadding(dp(18), dp(22), dp(18), dp(20));
        hero.setBackground(box(PANEL, Color.rgb(61, 61, 61), 18));
        root.addView(hero, full(0));
        ImageView logo = new ImageView(this);
        logo.setImageResource(dev.noloquideus.medialab.R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        hero.addView(logo, new LinearLayout.LayoutParams(dp(54), dp(54)));
        TextView title = text("Media Lab.", 29, WHITE, true);
        LinearLayout.LayoutParams tp = full(16); hero.addView(title, tp);
        TextView sub = text("ALL-IN-ONE MEDIA TOOLKIT", 11, MUTED, false);
        hero.addView(sub, full(3));
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        hero.addView(grid, full(14));
        for (int i = 0; i < TOOLS.length; i++) {
            final String name = TOOLS[i];
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(box(PANEL, Color.rgb(65,65,65), 12));
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = 0; gp.height = dp(86); gp.columnSpec = GridLayout.spec(i % 3, 1f);
            gp.rowSpec = GridLayout.spec(i / 3); gp.setMargins(dp(2),dp(2),dp(2),dp(2));
            grid.addView(card, gp);
            TextView glyph = text(GLYPHS[i], 28, WHITE, false);
            glyph.setGravity(Gravity.CENTER);
            card.addView(glyph);
            TextView label = text(name, 11, WHITE, false);
            label.setGravity(Gravity.CENTER);
            card.addView(label);
            card.setContentDescription(name);
            card.setOnClickListener(v -> showTool(name));
        }
        root.addView(text("LOCAL PROCESSING  ·  NO UPLOADS", 10, MUTED, true), full(20));
        root.addView(text("Audio  /  Video  /  Images", 15, WHITE, false), full(8));
    }

    private void showTool(String name) {
        tool = name; selected.clear();
        formatSpinner = null; startField = null; endField = null; widthField = null;
        screen();
        TextView back = text("‹  ALL TOOLS", 12, MUTED, true);
        back.setOnClickListener(v -> showHome()); root.addView(back);
        root.addView(text(name.toUpperCase(Locale.ROOT), 28, WHITE, true), full(26));
        root.addView(text(description(name), 14, MUTED, false), full(6));
        gap(26);
        TextView section = text("01  SOURCE FILE" + (name.equals("Merge") || name.equals("Batch") ? "S" : ""), 11, RED, true);
        root.addView(section);
        Button pick = button(name.equals("Merge") || name.equals("Batch") ? "+  SELECT FILES" : "+  SELECT FILE");
        pick.setOnClickListener(v -> pickFiles()); root.addView(pick, full(10));
        selectedLabel = text("No file selected", 13, MUTED, false);
        root.addView(selectedLabel, full(9));
        if (!name.equals("Metadata")) {
            root.addView(text("02  OUTPUT", 11, RED, true), full(28));
            if (name.equals("Convert") || name.equals("Batch") || name.equals("Extract")) {
                String[] formats = name.equals("Extract") ? new String[]{"mp3","flac","wav","m4a"} : new String[]{"mp4","webm","mp3","flac","wav","m4a","png","jpg","webp"};
                formatSpinner = new Spinner(this);
                ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, formats);
                formatSpinner.setAdapter(adapter);
                formatSpinner.setBackground(box(PANEL, Color.rgb(68,68,68), 10));
                root.addView(formatSpinner, full(10));
            }
            if (name.equals("Trim")) {
                startField = field("Start (seconds)", "0"); endField = field("End (seconds)", "10");
            }
            if (name.equals("Resize")) widthField = field("Width (pixels)", "1080");
        }
        runButton = button(name.equals("Metadata") ? "READ METADATA" : "PROCESS FILE" + (name.equals("Batch") ? "S" : ""));
        runButton.setBackground(box(RED, 0, 12)); runButton.setTextColor(Color.BLACK);
        runButton.setOnClickListener(v -> run()); root.addView(runButton, full(28));
        status = text("", 13, MUTED, false);
        status.setTextIsSelectable(true); root.addView(status, full(16));
    }

    private String description(String name) {
        switch (name) {
            case "Compress": return "Reduce file size locally.";
            case "Convert": return "Change audio, video or image format.";
            case "Trim": return "Keep a selected time range.";
            case "Merge": return "Join matching audio or video files in order.";
            case "Extract": return "Extract audio from a video file.";
            case "Metadata": return "Inspect format, duration and streams.";
            case "Resize": return "Resize an image while keeping its proportions.";
            case "Remove EXIF": return "Remove embedded metadata from a copy.";
            default: return "Convert several files to the same format.";
        }
    }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setTextSize(13); b.setAllCaps(false);
        b.setTextColor(WHITE); b.setBackground(box(PANEL, Color.rgb(68,68,68), 12));
        b.setMinHeight(dp(54)); return b;
    }
    private EditText field(String hint, String value) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setText(value); e.setHint(hint);
        e.setTextColor(WHITE); e.setHintTextColor(MUTED);
        e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        e.setPadding(dp(14),dp(12),dp(14),dp(12));
        e.setBackground(box(PANEL, Color.rgb(68,68,68), 10));
        root.addView(e, full(10)); return e;
    }
    private void pickFiles() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("*/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, tool.equals("Merge") || tool.equals("Batch"));
        startActivityForResult(i, PICK);
    }
    private String fileName(Uri uri) {
        try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception ignored) {}
        return "media";
    }
    private int number(EditText e) {
        try { return Integer.parseInt(e.getText().toString()); }
        catch (Exception ignored) { throw new IllegalArgumentException("Enter a valid number"); }
    }
    private void run() {
        if (selected.isEmpty()) { status.setText("Select a file first."); return; }
        final String operation = tool;
        final ArrayList<Uri> files = new ArrayList<>(selected);
        final String format = formatSpinner == null ? "" : formatSpinner.getSelectedItem().toString();
        final int start, end, width;
        try { start = startField == null ? 0 : number(startField); end = endField == null ? 0 : number(endField); width = widthField == null ? 0 : number(widthField); }
        catch (IllegalArgumentException ex) { status.setText(ex.getMessage()); return; }
        runButton.setEnabled(false); status.setText("Processing on device…");
        worker.execute(() -> {
            try {
                File dir = new File(getCacheDir(), "jobs"); dir.mkdirs();
                ArrayList<File> local = new ArrayList<>();
                for (int i = 0; i < files.size(); i++) {
                    String original = fileName(files.get(i));
                    String ext = MediaCommands.extension(original);
                    File copy = new File(dir, "input_" + i + (ext.isEmpty() ? "" : "." + ext));
                    try (InputStream in = getContentResolver().openInputStream(files.get(i)); OutputStream out = new FileOutputStream(copy)) {
                        if (in == null) throw new IllegalArgumentException("Cannot open " + original);
                        byte[] bytes = new byte[65536]; int n;
                        while ((n = in.read(bytes)) != -1) out.write(bytes, 0, n);
                    }
                    local.add(copy);
                }
                if (operation.equals("Metadata")) {
                    String info = FFprobeKit.getMediaInformation(local.get(0).getAbsolutePath()).getMediaInformation().getAllProperties().toString();
                    runOnUiThread(() -> { status.setText(info); runButton.setEnabled(true); });
                    return;
                }
                ArrayList<File> made = new ArrayList<>();
                int count = operation.equals("Batch") ? local.size() : 1;
                for (int i = 0; i < count; i++) {
                    File src = local.get(i);
                    String ext = outputExtension(operation, format, fileName(files.get(i)));
                    File out = new File(dir, "output_" + i + "." + ext);
                    List<String> paths = new ArrayList<>();
                    if (operation.equals("Batch")) paths.add(src.getAbsolutePath());
                    else for (File f : local) paths.add(f.getAbsolutePath());
                    List<String> args = MediaCommands.build(operation, paths, out.getAbsolutePath(), format, start, end, width);
                    com.arthenica.ffmpegkit.FFmpegSession session = FFmpegKit.executeWithArguments(args.toArray(new String[0]));
                    if (!ReturnCode.isSuccess(session.getReturnCode()) || !out.exists()) {
                        String detail = session.getAllLogsAsString();
                        throw new IllegalStateException("Conversion failed. " + (detail.length() > 350 ? detail.substring(detail.length() - 350) : detail));
                    }
                    made.add(out);
                }
                if (operation.equals("Batch")) {
                    batchFiles = made;
                    runOnUiThread(() -> { status.setText("Choose a folder for " + made.size() + " files."); runButton.setEnabled(true); Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE); startActivityForResult(intent, FOLDER); });
                } else {
                    pendingFile = made.get(0);
                    String original = fileName(files.get(0));
                    String base = original.contains(".") ? original.substring(0, original.lastIndexOf('.')) : original;
                    String name = base + "_" + operation.toLowerCase(Locale.ROOT).replace(' ', '_') + "." + MediaCommands.extension(pendingFile.getName());
                    runOnUiThread(() -> { status.setText("Choose where to save the result."); runButton.setEnabled(true); Intent save = new Intent(Intent.ACTION_CREATE_DOCUMENT); save.addCategory(Intent.CATEGORY_OPENABLE); save.setType("application/octet-stream"); save.putExtra(Intent.EXTRA_TITLE, name); startActivityForResult(save, SAVE); });
                }
            } catch (Exception ex) {
                runOnUiThread(() -> { status.setText(ex.getMessage()); runButton.setEnabled(true); });
            }
        });
    }
    private String outputExtension(String operation, String format, String original) {
        if (operation.equals("Extract")) return format;
        if (operation.equals("Convert") || operation.equals("Batch")) return format;
        String old = MediaCommands.extension(original);
        if (operation.equals("Compress") && MediaCommands.isImage(old)) return "jpg";
        return old.isEmpty() ? "mp4" : old;
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == PICK) {
            selected.clear();
            if (data.getClipData() != null) for (int i = 0; i < data.getClipData().getItemCount(); i++) selected.add(data.getClipData().getItemAt(i).getUri());
            else if (data.getData() != null) selected.add(data.getData());
            StringBuilder label = new StringBuilder();
            for (Uri uri : selected) { if (label.length() > 0) label.append("\n"); label.append("•  ").append(fileName(uri)); }
            selectedLabel.setText(label.toString());
        } else if (requestCode == SAVE && pendingFile != null) {
            try { copyToUri(pendingFile, data.getData()); status.setText("Saved successfully."); Toast.makeText(this, "File saved", Toast.LENGTH_SHORT).show(); }
            catch (Exception ex) { status.setText("Save failed: " + ex.getMessage()); }
        } else if (requestCode == FOLDER && batchFiles != null) {
            try {
                Uri tree = data.getData();
                Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
                for (File file : batchFiles) {
                    Uri output = DocumentsContract.createDocument(getContentResolver(), parent, "application/octet-stream", file.getName());
                    if (output == null) throw new IllegalStateException("Cannot create output file");
                    copyToUri(file, output);
                }
                status.setText("Saved " + batchFiles.size() + " files.");
            } catch (Exception ex) { status.setText("Save failed: " + ex.getMessage()); }
        }
    }
    private void copyToUri(File file, Uri uri) throws Exception {
        try (InputStream in = new FileInputStream(file); OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IllegalStateException("Cannot write output");
            byte[] buf = new byte[65536]; int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        }
    }
    @Override public void onBackPressed() { if (tool != null) showHome(); else super.onBackPressed(); }
    @Override protected void onDestroy() { worker.shutdownNow(); super.onDestroy(); }
}
