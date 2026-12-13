package net.kdt.pojavlaunch.modloaders;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseExpandableListAdapter;
import android.widget.ExpandableListAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class ForgeVersionListAdapter extends BaseExpandableListAdapter implements ExpandableListAdapter {
    private final List<String> mGameVersions;
    private final List<List<String>> mForgeVersions;
    private final LayoutInflater mLayoutInflater;

    public ForgeVersionListAdapter(List<String> forgeVersions, LayoutInflater layoutInflater) {
        this.mLayoutInflater = layoutInflater;
        mGameVersions = new ArrayList<>();
        mForgeVersions = new ArrayList<>();
        java.util.Map<String, List<String>> grouped = new java.util.HashMap<>();
        List<String> groupOrder = new ArrayList<>();
        for(String version : forgeVersions) {
            int dashIndex = version.indexOf("-");
            String gameVersion = version.substring(0, dashIndex);
            List<String> versionList = grouped.get(gameVersion);
            if(versionList == null) {
                versionList = new ArrayList<>();
                grouped.put(gameVersion, versionList);
                groupOrder.add(gameVersion);
            }
            versionList.add(version);
        }
        // maven-metadata is chronological, so the newest game version
        // (year-based 26.x included) and the newest build go on top.
        java.util.Collections.sort(groupOrder, (a, b) -> compareMcVersions(b, a));
        for (String gameVersion : groupOrder) {
            List<String> builds = grouped.get(gameVersion);
            java.util.Collections.reverse(builds);
            mGameVersions.add(gameVersion);
            mForgeVersions.add(builds);
        }
    }

    /** Numeric Minecraft version compare, missing components count as zero. */
    private static int compareMcVersions(String a, String b) {
        int[] left = numericParts(a);
        int[] right = numericParts(b);
        int length = Math.max(left.length, right.length);
        for (int i = 0; i < length; i++) {
            int l = i < left.length ? left[i] : 0;
            int r = i < right.length ? right[i] : 0;
            if (l != r) return l < r ? -1 : 1;
        }
        return 0;
    }

    private static int[] numericParts(String version) {
        String[] split = version.split("\\D+");
        List<Integer> parts = new ArrayList<>();
        for (String part : split) {
            if (part.isEmpty()) continue;
            try {
                parts.add(Integer.parseInt(part));
            } catch (NumberFormatException ignored) {
                break;
            }
        }
        int[] out = new int[parts.size()];
        for (int i = 0; i < out.length; i++) out[i] = parts.get(i);
        return out;
    }

    @Override
    public int getGroupCount() {
        return mGameVersions.size();
    }

    @Override
    public int getChildrenCount(int i) {
        return mForgeVersions.get(i).size();
    }

    @Override
    public Object getGroup(int i) {
        return getGameVersion(i);
    }

    @Override
    public Object getChild(int i, int i1) {
        return getForgeVersion(i, i1);
    }

    @Override
    public long getGroupId(int i) {
        return i;
    }

    @Override
    public long getChildId(int i, int i1) {
        return i1;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @Override
    public View getGroupView(int i, boolean b, View convertView, ViewGroup viewGroup) {
        if(convertView == null)
            convertView = mLayoutInflater.inflate(net.kdt.pojavlaunch.R.layout.list_item_mod_group, viewGroup, false);

        ((TextView) convertView.findViewById(android.R.id.text1)).setText(getGameVersion(i));

        return convertView;
    }

    @Override
    public View getChildView(int i, int i1, boolean b, View convertView, ViewGroup viewGroup) {
        if(convertView == null)
            convertView = mLayoutInflater.inflate(net.kdt.pojavlaunch.R.layout.list_item_mod_version, viewGroup, false);
        ((TextView) convertView.findViewById(android.R.id.text1)).setText(getForgeVersion(i, i1));
        android.widget.ImageView icon = convertView.findViewById(net.kdt.pojavlaunch.R.id.mod_icon);
        if (icon != null) {
            icon.setImageResource(net.kdt.pojavlaunch.R.drawable.ic_forge);
        }
        return convertView;
    }

    private String getGameVersion(int i) {
        return mGameVersions.get(i);
    }

    private String getForgeVersion(int i, int i1){
        return mForgeVersions.get(i).get(i1);
    }

    @Override
    public boolean isChildSelectable(int i, int i1) {
        return true;
    }
}
