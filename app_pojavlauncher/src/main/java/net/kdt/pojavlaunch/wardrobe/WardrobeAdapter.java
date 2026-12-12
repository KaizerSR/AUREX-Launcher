package net.kdt.pojavlaunch.wardrobe;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.R;

import java.util.ArrayList;
import java.util.List;

/** One grid of wardrobe entries (emotes or cosmetics). */
public class WardrobeAdapter extends RecyclerView.Adapter<WardrobeAdapter.Holder> {
    /** A single selectable row, already flattened from either catalogue. */
    public static final class Entry {
        public final String id;
        public final String label;
        public final String tag;
        public final int color;

        public Entry(String id, String label, String tag, int color) {
            this.id = id;
            this.label = label;
            this.tag = tag;
            this.color = color;
        }
    }

    public interface Listener {
        void onPick(@NonNull Entry entry);
    }

    private final List<Entry> mItems = new ArrayList<>();
    private final Listener mListener;
    private String mSelectedId;

    public WardrobeAdapter(Listener listener) {
        mListener = listener;
    }

    public void submit(List<Entry> items) {
        mItems.clear();
        mItems.addAll(items);
        notifyDataSetChanged();
    }

    public void setSelectedId(String id) {
        if (id == null ? mSelectedId == null : id.equals(mSelectedId)) return;
        mSelectedId = id;
        notifyDataSetChanged();
    }

    public String getSelectedId() {
        return mSelectedId;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_wardrobe, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Entry entry = mItems.get(position);
        boolean selected = entry.id.equals(mSelectedId);
        holder.badge.setText(initialOf(entry.label));
        holder.badge.setBackgroundTintList(ColorStateList.valueOf(entry.color));
        holder.name.setText(entry.label);
        holder.tag.setText(entry.tag);
        holder.itemView.setSelected(selected);
        holder.itemView.setAlpha(selected ? 1f : 0.82f);
        holder.badge.setScaleX(selected ? 1.12f : 1f);
        holder.badge.setScaleY(selected ? 1.12f : 1f);
        holder.itemView.setOnClickListener(v -> {
            setSelectedId(entry.id);
            mListener.onPick(entry);
        });
    }

    private static String initialOf(String label) {
        if (label == null || label.isEmpty()) return "?";
        int space = label.indexOf(' ');
        if (space > 0 && space + 1 < label.length()) {
            return (label.substring(0, 1) + label.substring(space + 1, space + 2)).toUpperCase();
        }
        return label.substring(0, 1).toUpperCase();
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView badge;
        final TextView name;
        final TextView tag;

        Holder(@NonNull View itemView) {
            super(itemView);
            badge = itemView.findViewById(R.id.wardrobe_item_badge);
            name = itemView.findViewById(R.id.wardrobe_item_name);
            tag = itemView.findViewById(R.id.wardrobe_item_tag);
        }
    }
}
