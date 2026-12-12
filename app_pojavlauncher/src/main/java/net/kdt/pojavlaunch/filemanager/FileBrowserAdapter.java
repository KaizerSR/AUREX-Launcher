package net.kdt.pojavlaunch.filemanager;

import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.R;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Lists one directory: folders first, with an icon per file kind. */
public class FileBrowserAdapter extends RecyclerView.Adapter<FileBrowserAdapter.Holder> {
    public interface Listener {
        void onOpen(File file);
        void onActions(File file);
    }

    private static final SimpleDateFormat DATE_FORMAT =
            new SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US);

    private final List<File> mItems = new ArrayList<>();
    private final Listener mListener;

    public FileBrowserAdapter(Listener listener) {
        mListener = listener;
    }

    public void setItems(List<File> items) {
        mItems.clear();
        mItems.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file_entry, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        File file = mItems.get(position);
        boolean directory = file.isDirectory();
        holder.icon.setImageResource(iconFor(file));
        holder.name.setText(file.getName());
        if (directory) {
            holder.meta.setText("Folder");
        } else {
            holder.meta.setText(Formatter.formatFileSize(holder.itemView.getContext(), file.length())
                    + "  \u00b7  " + DATE_FORMAT.format(new Date(file.lastModified())));
        }
        holder.chevron.setVisibility(directory ? View.VISIBLE : View.INVISIBLE);
        holder.itemView.setOnClickListener(v -> mListener.onOpen(file));
        holder.itemView.setOnLongClickListener(v -> {
            mListener.onActions(file);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    private static int iconFor(File file) {
        if (file.isDirectory()) return R.drawable.ic_fs_folder;
        String name = file.getName().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String extension = dot >= 0 ? name.substring(dot + 1) : "";
        switch (extension) {
            case "png":
            case "jpg":
            case "jpeg":
            case "gif":
            case "webp":
            case "bmp":
                return R.drawable.ic_fs_image;
            case "zip":
            case "jar":
            case "aar":
            case "apk":
            case "tar":
            case "gz":
            case "xz":
            case "7z":
                return R.drawable.ic_fs_archive;
            case "json":
            case "cfg":
            case "conf":
            case "toml":
            case "ini":
            case "properties":
            case "yml":
            case "yaml":
            case "txt":
            case "log":
            case "md":
            case "dat":
            case "sh":
                return R.drawable.ic_fs_text;
            default:
                return R.drawable.ic_fs_file;
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView meta;
        final ImageView chevron;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.file_entry_icon);
            name = itemView.findViewById(R.id.file_entry_name);
            meta = itemView.findViewById(R.id.file_entry_meta);
            chevron = itemView.findViewById(R.id.file_entry_chevron);
        }
    }
}
