package net.kdt.pojavlaunch.modloaders.modpacks.api;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kdt.mcgui.ProgressLayout;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.modloaders.modpacks.InstalledContentTracker;
import net.kdt.pojavlaunch.modloaders.modpacks.InstalledModFolder;
import net.kdt.pojavlaunch.modloaders.modpacks.models.ModDetail;
import net.kdt.pojavlaunch.progresskeeper.DownloaderProgressWrapper;
import net.kdt.pojavlaunch.utils.DownloadUtils;
import net.kdt.pojavlaunch.utils.ProfileDetection;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Resolves and downloads missing "required" Modrinth dependencies matching the
 * active profile's Minecraft version and mod loader.
 */
public final class ModrinthDependencyResolver {
    private static final String TAG = "ModrinthDeps";
    private static final String MODRINTH_API_BASE = "https://api.modrinth.com/v2";

    public static final class ResolvedDependency {
        @NonNull public final String projectId;
        @NonNull public final String title;
        @NonNull public final String versionName;
        @NonNull public final String downloadUrl;
        @NonNull public final String fileName;
        @Nullable public final String imageUrl;

        public ResolvedDependency(@NonNull String projectId,
                                  @NonNull String title,
                                  @NonNull String versionName,
                                  @NonNull String downloadUrl,
                                  @NonNull String fileName,
                                  @Nullable String imageUrl) {
            this.projectId = projectId;
            this.title = title;
            this.versionName = versionName;
            this.downloadUrl = downloadUrl;
            this.fileName = fileName;
            this.imageUrl = imageUrl;
        }
    }

    private ModrinthDependencyResolver() {}

    @NonNull
    public static List<String> getRequiredDependencyIds(@Nullable ModDetail detail, int versionIndex) {
        if (detail == null || detail.versionDependencyIds == null
                || versionIndex < 0 || versionIndex >= detail.versionDependencyIds.length) {
            return Collections.emptyList();
        }
        String[] ids = detail.versionDependencyIds[versionIndex];
        if (ids == null || ids.length == 0) return Collections.emptyList();

        String[] types = (detail.versionDependencyTypes != null
                && versionIndex < detail.versionDependencyTypes.length)
                ? detail.versionDependencyTypes[versionIndex] : null;

        Set<String> unique = new LinkedHashSet<>();
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            if (id == null || id.trim().isEmpty()) continue;
            String type = (types != null && i < types.length) ? types[i] : "required";
            if (type == null || "required".equalsIgnoreCase(type.trim())) {
                unique.add(id.trim());
            }
        }
        return new ArrayList<>(unique);
    }

    @NonNull
    public static List<ResolvedDependency> resolveMissing(@NonNull Context appContext,
                                                          @Nullable String profileKey,
                                                          @Nullable String contentType,
                                                          @NonNull File targetDir,
                                                          @Nullable MinecraftProfile profile,
                                                          @Nullable String mcVersion,
                                                          @NonNull List<String> requiredProjectIds) {
        if (requiredProjectIds.isEmpty()) return Collections.emptyList();

        String effectiveType = (contentType == null || contentType.isEmpty()) ? "mod" : contentType;
        ApiHandler api = new ApiHandler(MODRINTH_API_BASE);
        List<ResolvedDependency> missing = new ArrayList<>();

        for (String projectId : requiredProjectIds) {
            try {
                if (InstalledContentTracker.queryState(
                        appContext, profileKey, effectiveType, projectId, targetDir)
                        != InstalledContentTracker.STATE_NONE) {
                    continue;
                }

                ResolvedDependency dep = resolveSingleDependency(
                        api, projectId, targetDir, profile, mcVersion, effectiveType);
                if (dep != null) {
                    missing.add(dep);
                }
            } catch (Throwable t) {
                Log.w(TAG, "Failed resolving dependency " + projectId + ": " + t.getMessage());
            }
        }
        return missing;
    }

    @Nullable
    private static ResolvedDependency resolveSingleDependency(@NonNull ApiHandler api,
                                                              @NonNull String projectId,
                                                              @NonNull File targetDir,
                                                              @Nullable MinecraftProfile profile,
                                                              @Nullable String mcVersion,
                                                              @NonNull String contentType) {
        String title = projectId;
        String iconUrl = null;
        try {
            JsonObject proj = api.get("project/" + projectId, JsonObject.class);
            if (proj != null) {
                if (proj.has("title") && !proj.get("title").isJsonNull()) {
                    String t = proj.get("title").getAsString().trim();
                    if (!t.isEmpty()) title = t;
                }
                if (proj.has("icon_url") && !proj.get("icon_url").isJsonNull()) {
                    iconUrl = proj.get("icon_url").getAsString();
                }
            }
        } catch (Throwable ignored) {}

        JsonArray versions = api.get("project/" + projectId + "/version", JsonArray.class);
        if (versions == null || versions.size() == 0) return null;

        JsonObject fallbackCandidate = null;
        JsonObject chosenVersion = null;

        for (JsonElement elem : versions) {
            if (elem == null || !elem.isJsonObject()) continue;
            JsonObject ver = elem.getAsJsonObject();
            JsonObject primaryFile = firstFile(ver);
            if (primaryFile == null) continue;

            if (fallbackCandidate == null) {
                fallbackCandidate = ver;
            }

            boolean versionOk = true;
            if (mcVersion != null && !mcVersion.isEmpty()) {
                versionOk = false;
                if (ver.has("game_versions") && ver.get("game_versions").isJsonArray()) {
                    for (JsonElement gv : ver.getAsJsonArray("game_versions")) {
                        if (gv != null && !gv.isJsonNull()
                                && ProfileDetection.isVersionCompatible(mcVersion, gv.getAsString().trim())) {
                            versionOk = true;
                            break;
                        }
                    }
                }
            }
            if (!versionOk) continue;

            String[] loaders = readStringArray(ver, "loaders");
            boolean loaderOk = ProfileDetection.isLoaderCompatible(profile, contentType, loaders, mcVersion);
            if (!loaderOk) continue;

            chosenVersion = ver;
            break;
        }

        if (chosenVersion == null && (mcVersion == null || mcVersion.isEmpty())) {
            chosenVersion = fallbackCandidate;
        }
        if (chosenVersion == null) return null;

        JsonObject fileObj = firstFile(chosenVersion);
        if (fileObj == null) return null;

        String url = safeString(fileObj, "url");
        if (url == null || url.isEmpty()) return null;

        String fileName = safeString(fileObj, "filename");
        if (fileName == null || fileName.isEmpty()) {
            fileName = fileNameFromUrl(url);
        }
        if (fileName.isEmpty()) fileName = projectId + ".jar";
        if (!fileName.contains(".")) fileName = fileName + ".jar";

        // Skip if already present (enabled or disabled) in the target folder.
        if (new File(targetDir, fileName).isFile()
                || new File(targetDir, fileName + ".disabled").isFile()) {
            return null;
        }

        String verLabel = safeString(chosenVersion, "version_number");
        if (verLabel == null || verLabel.isEmpty()) verLabel = safeString(chosenVersion, "name");
        if (verLabel == null || verLabel.isEmpty()) verLabel = "latest";

        return new ResolvedDependency(projectId, title, verLabel, url, fileName, iconUrl);
    }

    public static int downloadDependencies(@NonNull Context appContext,
                                           @Nullable String profileKey,
                                           @Nullable String contentType,
                                           @NonNull File targetDir,
                                           @NonNull List<ResolvedDependency> deps) {
        String effectiveType = (contentType == null || contentType.isEmpty()) ? "mod" : contentType;
        int installedCount = 0;
        for (ResolvedDependency dep : deps) {
            if (dep == null) continue;
            File target = new File(targetDir, dep.fileName);
            if (target.isFile() && target.length() > 0) {
                installedCount++;
                continue;
            }
            File tmp = new File(targetDir, dep.fileName + ".part");
            if (tmp.isFile()) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
            }
            try {
                DownloaderProgressWrapper monitor = new DownloaderProgressWrapper(
                        R.string.modpack_download_downloading_mods,
                        ProgressLayout.INSTALL_MODPACK,
                        dep.title,
                        dep.versionName,
                        dep.imageUrl,
                        effectiveType
                );
                DownloadUtils.downloadFileMonitored(dep.downloadUrl, tmp, null, monitor);
                if (tmp.isFile() && tmp.length() > 0 && tmp.renameTo(target)) {
                    InstalledContentTracker.markInstalled(
                            appContext, profileKey, effectiveType, dep.projectId, dep.versionName, dep.fileName);
                    InstalledContentTracker.recordLatestKnown(
                            appContext, effectiveType, dep.projectId, dep.versionName);
                    installedCount++;
                } else {
                    //noinspection ResultOfMethodCallIgnored
                    tmp.delete();
                }
            } catch (IOException e) {
                //noinspection ResultOfMethodCallIgnored
                tmp.delete();
                Log.w(TAG, "Failed downloading dependency " + dep.title + ": " + e.getMessage());
            }
        }
        InstalledModFolder.invalidate();
        return installedCount;
    }

    @Nullable
    private static JsonObject firstFile(@NonNull JsonObject versionObj) {
        if (!versionObj.has("files") || !versionObj.get("files").isJsonArray()) return null;
        JsonArray files = versionObj.getAsJsonArray("files");
        if (files.size() == 0) return null;
        for (JsonElement e : files) {
            if (e != null && e.isJsonObject()) {
                JsonObject f = e.getAsJsonObject();
                if (f.has("primary") && !f.get("primary").isJsonNull()
                        && f.get("primary").getAsBoolean()) {
                    return f;
                }
            }
        }
        JsonElement first = files.get(0);
        return (first != null && first.isJsonObject()) ? first.getAsJsonObject() : null;
    }

    @NonNull
    private static String[] readStringArray(@NonNull JsonObject obj, @NonNull String key) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) return new String[0];
        JsonArray arr = obj.getAsJsonArray(key);
        List<String> out = new ArrayList<>(arr.size());
        for (JsonElement e : arr) {
            if (e != null && !e.isJsonNull()) out.add(e.getAsString());
        }
        return out.toArray(new String[0]);
    }

    @Nullable
    private static String safeString(@NonNull JsonObject obj, @NonNull String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return null;
        try {
            return obj.get(key).getAsString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    @NonNull
    private static String fileNameFromUrl(@NonNull String url) {
        String n = url;
        int q = n.indexOf('?');
        if (q > 0) n = n.substring(0, q);
        int slash = n.lastIndexOf('/');
        if (slash >= 0) n = n.substring(slash + 1);
        return n.trim();
    }
}
