package net.kdt.pojavlaunch.filemanager;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * In-app file browser used by the "open game folder" actions.
 *
 * <p>The launcher used to hand the folder to an external file manager through
 * {@link Tools#openPath}. This activity keeps the user inside the app: it lists
 * one directory at a time, never navigates above the folder it was opened with,
 * and opens files through the same FileProvider the recordings screen uses.
 */
public class FileBrowserActivity extends AppCompatActivity {
    public static final String EXTRA_START_DIR = "start_dir";
    public static final String EXTRA_TITLE = "title";

    private final ExecutorService mLoader = Executors.newSingleThreadExecutor();

    private File mRoot;
    private File mCurrent;
    private int mLoadToken;

    private TextView mPathView;
    private RecyclerView mListView;
    private View mEmptyView;
    private FileBrowserAdapter mAdapter;

    /** Opens {@code directory} in the built-in browser. */
    public static void open(@Nullable Context context, @Nullable File directory) {
        if (context == null || directory == null) return;
        Intent intent = new Intent(context, FileBrowserActivity.class)
                .putExtra(EXTRA_START_DIR, directory.getAbsolutePath());
        if (!(context instanceof android.app.Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_file_browser);

        mPathView = findViewById(R.id.file_browser_path);
        mListView = findViewById(R.id.file_browser_list);
        mEmptyView = findViewById(R.id.file_browser_empty);

        String title = getIntent().getStringExtra(EXTRA_TITLE);
        ((TextView) findViewById(R.id.file_browser_title))
                .setText(TextUtils.isEmpty(title) ? "FILES" : title);

        File start = resolveStartDirectory();
        mRoot = start;
        mCurrent = start;

        findViewById(R.id.file_browser_back).setOnClickListener(v -> goUp());

        mAdapter = new FileBrowserAdapter(new FileBrowserAdapter.Listener() {
            @Override
            public void onOpen(File file) {
                if (file.isDirectory()) load(file);
                else openFile(file);
            }

            @Override
            public void onActions(File file) {
                showActions(file);
            }
        });
        mListView.setLayoutManager(new LinearLayoutManager(this));
        mListView.setAdapter(mAdapter);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!goUp()) finish();
            }
        });

        load(start);
    }

    private File resolveStartDirectory() {
        String extra = getIntent().getStringExtra(EXTRA_START_DIR);
        File start = TextUtils.isEmpty(extra) ? new File(Tools.DIR_GAME_HOME) : new File(extra);
        if (!start.exists()) {
            //noinspection ResultOfMethodCallIgnored
            start.mkdirs();
        }
        if (!start.isDirectory()) {
            File parent = start.getParentFile();
            start = parent != null ? parent : new File(Tools.DIR_GAME_HOME);
        }
        try {
            return start.getCanonicalFile();
        } catch (Exception ignored) {
            return start.getAbsoluteFile();
        }
    }

    /** Moves one level up; returns false at the folder the browser was opened with. */
    private boolean goUp() {
        if (mCurrent == null || mRoot == null || mCurrent.equals(mRoot)) return false;
        File parent = mCurrent.getParentFile();
        if (parent == null) return false;
        load(parent);
        return true;
    }

    private void load(File dir) {
        if (dir == null) return;
        mCurrent = dir;
        mPathView.setText(dir.getAbsolutePath());

        final int token = ++mLoadToken;
        mLoader.execute(() -> {
            File[] listed = dir.listFiles();
            final List<File> entries = new ArrayList<>();
            if (listed != null) {
                entries.addAll(Arrays.asList(listed));
                Collections.sort(entries, (a, b) -> {
                    boolean dirA = a.isDirectory();
                    boolean dirB = b.isDirectory();
                    if (dirA != dirB) return dirA ? -1 : 1;
                    return a.getName().compareToIgnoreCase(b.getName());
                });
            }
            final boolean readable = listed != null;
            runOnUiThread(() -> {
                if (token != mLoadToken || isFinishing() || isDestroyed()) return;
                mAdapter.setItems(entries);
                mEmptyView.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
                if (!readable) {
                    Toast.makeText(this, "This folder cannot be read",
                            Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void openFile(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".provider", file);
            Intent view = new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, mimeTypeOf(file))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(view, file.getName()));
        } catch (Throwable t) {
            showProperties(file);
        }
    }

    private void showActions(File file) {
        final List<String> actions = new ArrayList<>();
        actions.add("Open");
        if (!file.isDirectory()) actions.add("Share");
        actions.add("Copy path");
        actions.add("Properties");

        new AlertDialog.Builder(this)
                .setTitle(file.getName())
                .setItems(actions.toArray(new String[0]), (dialog, which) -> {
                    String action = actions.get(which);
                    if ("Open".equals(action)) {
                        if (file.isDirectory()) load(file);
                        else openFile(file);
                    } else if ("Share".equals(action)) {
                        shareFile(file);
                    } else if ("Copy path".equals(action)) {
                        copyPath(file);
                    } else {
                        showProperties(file);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void shareFile(File file) {
        try {
            Uri uri = FileProvider.getUriForFile(this,
                    getPackageName() + ".provider", file);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType(mimeTypeOf(file))
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, file.getName()));
        } catch (Throwable t) {
            Toast.makeText(this, "Nothing can share this file", Toast.LENGTH_SHORT).show();
        }
    }

    private void copyPath(File file) {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        clipboard.setPrimaryClip(ClipData.newPlainText("path", file.getAbsolutePath()));
        Toast.makeText(this, "Path copied", Toast.LENGTH_SHORT).show();
    }

    private void showProperties(File file) {
        String modified = DateFormat.getDateTimeInstance(
                DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(file.lastModified()));
        String message = file.getAbsolutePath()
                + "\n\n" + (file.isDirectory() ? "Folder"
                        : Formatter.formatFileSize(this, file.length()))
                + "\nModified " + modified;
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setTitle(file.getName())
                .setMessage(message)
                .setPositiveButton("Copy path", (d, w) -> copyPath(file))
                .setNegativeButton(android.R.string.cancel, null);
        if (!file.isDirectory()) {
            dialog.setNeutralButton("Share", (d, w) -> shareFile(file));
        }
        dialog.show();
    }

    private static String mimeTypeOf(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
            if (mime != null) return mime;
            switch (extension) {
                case "jar":
                case "litemod":
                    return "application/java-archive";
                case "json":
                    return "application/json";
                case "log":
                case "txt":
                case "cfg":
                case "conf":
                case "properties":
                    return "text/plain";
                case "dat":
                    return "application/octet-stream";
                default:
                    break;
            }
        }
        return "application/octet-stream";
    }

    @Override
    protected void onDestroy() {
        mLoader.shutdownNow();
        super.onDestroy();
    }
}
