package net.kdt.pojavlaunch.wardrobe;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import net.kdt.pojavlaunch.PojavProfile;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.UiMotion;
import net.kdt.pojavlaunch.skins.SkinResolver;
import net.kdt.pojavlaunch.ui.SkinGLRenderer;
import net.kdt.pojavlaunch.value.MinecraftAccount;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Emotes and cosmetics: a 3D skin preview on the right, the catalogue on the
 * left, eight emote slots and the two in-game keybinds.
 */
public class WardrobeActivity extends AppCompatActivity implements WardrobeAdapter.Listener {
    private static final int TAB_EMOTES = 0;
    private static final int TAB_COSMETICS = 1;

    private GLSurfaceView mPreview;
    private SkinGLRenderer mRenderer;
    private RecyclerView mList;
    private WardrobeAdapter mAdapter;
    private LinearLayout mSlotsRow;
    private HorizontalScrollView mSlotsScroll;
    private HorizontalScrollView mCategoryScroll;
    private LinearLayout mCategoryRow;
    private TextView mTabEmotes, mTabCosmetics;
    private TextView mBindEmotes, mBindCosmetics;
    private TextView mPreviewTitle, mPreviewSub;

    private int mTab = TAB_EMOTES;
    private int mCosmeticCategory = CosmeticCatalog.CAT_WINGS;
    private String mSelectedEmoteId;
    private ValueAnimator mEmoteAnimator;
    private boolean mDragging;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_wardrobe);

        mPreview = findViewById(R.id.wardrobe_preview);
        mList = findViewById(R.id.wardrobe_list);
        mSlotsRow = findViewById(R.id.wardrobe_slots);
        mSlotsScroll = findViewById(R.id.wardrobe_slots_scroll);
        mCategoryScroll = findViewById(R.id.wardrobe_category_scroll);
        mCategoryRow = findViewById(R.id.wardrobe_category_row);
        mTabEmotes = findViewById(R.id.wardrobe_tab_emotes);
        mTabCosmetics = findViewById(R.id.wardrobe_tab_cosmetics);
        mBindEmotes = findViewById(R.id.wardrobe_bind_emotes);
        mBindCosmetics = findViewById(R.id.wardrobe_bind_cosmetics);
        mPreviewTitle = findViewById(R.id.wardrobe_preview_title);
        mPreviewSub = findViewById(R.id.wardrobe_preview_sub);

        findViewById(R.id.wardrobe_back).setOnClickListener(v -> finish());
        mTabEmotes.setOnClickListener(v -> switchTab(TAB_EMOTES));
        mTabCosmetics.setOnClickListener(v -> switchTab(TAB_COSMETICS));

        mBindEmotes.setOnClickListener(v -> promptBind(WardrobeStore.BIND_EMOTES, mBindEmotes));
        mBindCosmetics.setOnClickListener(v -> promptBind(WardrobeStore.BIND_COSMETICS, mBindCosmetics));

        mAdapter = new WardrobeAdapter(this);
        mList.setLayoutManager(new GridLayoutManager(this, 3));
        mList.setAdapter(mAdapter);
        mList.setItemAnimator(null);

        setupPreview();
        buildSlots();
        buildCategoryChips();
        refreshBindLabels();
        switchTab(TAB_EMOTES);
        UiMotion.revealScreen(findViewById(R.id.wardrobe_root));
    }

    // ---------------------------------------------------------------------
    // 3D preview
    // ---------------------------------------------------------------------

    private void setupPreview() {
        mRenderer = new SkinGLRenderer(this);
        mRenderer.mAutoRotate = true;
        mRenderer.mAngleX = 22f;
        mRenderer.mAngleY = -4f;
        mRenderer.mZoomFactor = 1.05f;
        loadSkinAndCape();
        mPreview.setEGLContextClientVersion(2);
        mPreview.setRenderer(mRenderer);
        mPreview.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        mPreview.setOnTouchListener(this::onPreviewTouch);
    }

    private void loadSkinAndCape() {
        Bitmap skin = null;
        Bitmap cape = null;
        try {
            MinecraftAccount account = PojavProfile.getCurrentProfileContent(this, null);
            if (account != null) {
                File skinFile = SkinResolver.resolve(account);
                skin = SkinResolver.decode(skinFile);
                File capeFile = new File(Tools.DIR_DATA + "/capes/" + account.username + "_cape.png");
                if (capeFile.isFile()) {
                    cape = BitmapFactory.decodeFile(capeFile.getAbsolutePath());
                }
            }
        } catch (Throwable ignored) {
        }
        if (skin == null) skin = defaultSkin();
        mRenderer.setTexture(skin, cape);
    }

    /** Neutral fallback so the preview is never a blank box. */
    private static Bitmap defaultSkin() {
        Bitmap bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(0xFF8D5524);
        return bitmap;
    }

    private boolean onPreviewTouch(View view, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mDragging = true;
                mRenderer.mAutoRotate = false;
                mRenderer.mLastX = event.getX();
                mRenderer.mLastY = event.getY();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!mDragging) return true;
                float x = event.getX(), y = event.getY();
                mRenderer.mAngleX += (x - mRenderer.mLastX) * 0.45f;
                mRenderer.mAngleY = Math.max(-30f, Math.min(30f,
                        mRenderer.mAngleY + (y - mRenderer.mLastY) * 0.35f));
                mRenderer.mLastX = x;
                mRenderer.mLastY = y;
                mPreview.requestRender();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mDragging = false;
                mPreview.postDelayed(() -> mRenderer.mAutoRotate = true, 2200L);
                return true;
            default:
                return false;
        }
    }

    // ---------------------------------------------------------------------
    // Tabs and catalogues
    // ---------------------------------------------------------------------

    private void switchTab(int tab) {
        mTab = tab;
        boolean emotes = tab == TAB_EMOTES;
        styleTab(mTabEmotes, emotes);
        styleTab(mTabCosmetics, !emotes);
        mSlotsScroll.setVisibility(emotes ? View.VISIBLE : View.GONE);
        mCategoryScroll.setVisibility(emotes ? View.GONE : View.VISIBLE);
        if (emotes) {
            showEmoteList();
        } else {
            showCosmeticList();
        }
    }

    private void styleTab(TextView tab, boolean selected) {
        tab.setBackgroundResource(selected
                ? R.drawable.bg_zero_btn_purple_grad : R.drawable.bg_zero_btn_ghost);
        tab.setTextColor(selected ? 0xFFFFFFFF : ContextCompat.getColor(this, R.color.zero_text_secondary));
    }

    private void showEmoteList() {
        List<WardrobeAdapter.Entry> entries = new ArrayList<>();
        for (EmoteCatalog.Emote emote : EmoteCatalog.all()) {
            entries.add(new WardrobeAdapter.Entry(emote.id, emote.label,
                    emote.loop ? "LOOP" : "ONCE", EmoteCatalog.colorFor(emote)));
        }
        mAdapter.submit(entries);
        mAdapter.setSelectedId(mSelectedEmoteId);
        mPreviewTitle.setText("Emotes");
        mPreviewSub.setText("Pick an emote, then a slot below");
    }

    private void showCosmeticList() {
        List<WardrobeAdapter.Entry> entries = new ArrayList<>();
        for (CosmeticCatalog.Cosmetic item : CosmeticCatalog.byCategory(mCosmeticCategory)) {
            entries.add(new WardrobeAdapter.Entry(item.id, item.label,
                    item.animated ? "ANIMATED" : CosmeticCatalog.categoryName(item.category),
                    item.color));
        }
        mAdapter.submit(entries);
        mAdapter.setSelectedId(WardrobeStore.getCosmetic(this, mCosmeticCategory));
        mPreviewTitle.setText(CosmeticCatalog.categoryName(mCosmeticCategory));
        mPreviewSub.setText("Equipped looks apply to this account");
    }

    private void buildCategoryChips() {
        mCategoryRow.removeAllViews();
        for (int category = 0; category < CosmeticCatalog.CATEGORY_COUNT; category++) {
            final int value = category;
            TextView chip = new TextView(this);
            chip.setText(CosmeticCatalog.categoryName(category));
            chip.setTextSize(11f);
            chip.setGravity(android.view.Gravity.CENTER);
            chip.setPadding(dp(14), 0, dp(14), 0);
            chip.setHeight(dp(30));
            chip.setTextColor(ContextCompat.getColor(this, R.color.zero_text_primary));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
            params.rightMargin = dp(6);
            chip.setLayoutParams(params);
            chip.setOnClickListener(v -> {
                mCosmeticCategory = value;
                styleCategoryChips();
                showCosmeticList();
            });
            mCategoryRow.addView(chip);
        }
        styleCategoryChips();
    }

    private void styleCategoryChips() {
        for (int i = 0; i < mCategoryRow.getChildCount(); i++) {
            TextView chip = (TextView) mCategoryRow.getChildAt(i);
            boolean selected = i == mCosmeticCategory;
            chip.setBackgroundResource(selected
                    ? R.drawable.bg_zero_btn_purple_grad : R.drawable.bg_zero_btn_ghost);
        }
    }

    // ---------------------------------------------------------------------
    // Emote slots
    // ---------------------------------------------------------------------

    private void buildSlots() {
        mSlotsRow.removeAllViews();
        String[] slots = WardrobeStore.getEmoteSlots(this);
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < WardrobeStore.EMOTE_SLOTS; i++) {
            final int index = i;
            View slot = inflater.inflate(R.layout.item_emote_slot, mSlotsRow, false);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(52), dp(52));
            params.rightMargin = dp(6);
            slot.setLayoutParams(params);
            bindSlot(slot, slots[i], index);
            slot.setOnClickListener(v -> onSlotTapped(index));
            slot.setOnLongClickListener(v -> {
                WardrobeStore.setEmoteSlot(this, index, null);
                buildSlots();
                Toast.makeText(this, "Slot " + (index + 1) + " cleared", Toast.LENGTH_SHORT).show();
                return true;
            });
            mSlotsRow.addView(slot);
        }
    }

    private void bindSlot(View slot, @Nullable String emoteId, int index) {
        TextView initial = slot.findViewById(R.id.emote_slot_initial);
        TextView number = slot.findViewById(R.id.emote_slot_number);
        EmoteCatalog.Emote emote = EmoteCatalog.byId(emoteId);
        initial.setText(emote == null ? "+" : emote.label.substring(0, 1).toUpperCase());
        number.setText(String.valueOf(index + 1));
        slot.setAlpha(emote == null ? 0.55f : 1f);
    }

    private void onSlotTapped(int index) {
        if (mTab != TAB_EMOTES) return;
        if (mSelectedEmoteId == null) {
            EmoteCatalog.Emote equipped = EmoteCatalog.byId(WardrobeStore.getEmoteSlots(this)[index]);
            if (equipped != null) {
                mSelectedEmoteId = equipped.id;
                mAdapter.setSelectedId(equipped.id);
                playEmote(equipped);
            } else {
                Toast.makeText(this, "Pick an emote first", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        WardrobeStore.setEmoteSlot(this, index, mSelectedEmoteId);
        buildSlots();
        Toast.makeText(this, "Emote equipped to slot " + (index + 1), Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------------
    // Selection
    // ---------------------------------------------------------------------

    @Override
    public void onPick(WardrobeAdapter.Entry entry) {
        if (mTab == TAB_EMOTES) {
            EmoteCatalog.Emote emote = EmoteCatalog.byId(entry.id);
            mSelectedEmoteId = entry.id;
            mPreviewTitle.setText(emote != null ? emote.label : "Emote");
            mPreviewSub.setText("Tap a slot below to equip it");
            playEmote(emote);
        } else {
            CosmeticCatalog.Cosmetic item = CosmeticCatalog.byId(entry.id);
            WardrobeStore.setCosmetic(this, mCosmeticCategory, entry.id);
            mPreviewTitle.setText(item != null ? item.label : "Cosmetic");
            mPreviewSub.setText(CosmeticCatalog.categoryName(mCosmeticCategory)
                    + (item != null && item.animated ? "  ·  animated" : ""));
        }
    }

    private void playEmote(@Nullable EmoteCatalog.Emote emote) {
        if (mEmoteAnimator != null) {
            mEmoteAnimator.cancel();
            mEmoteAnimator = null;
        }
        if (emote == null) {
            applyPose(null, 0f);
            mPreview.requestRender();
            return;
        }
        mEmoteAnimator = ValueAnimator.ofFloat(0f, 1f);
        mEmoteAnimator.setDuration(emote.durationMs);
        mEmoteAnimator.setRepeatCount(emote.loop ? ValueAnimator.INFINITE : 0);
        mEmoteAnimator.setInterpolator(new LinearInterpolator());
        mEmoteAnimator.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();
            float weight = (float) Math.sin(Math.PI * t);
            applyPose(emote, weight);
            if (mPreview != null) mPreview.requestRender();
        });
        mEmoteAnimator.start();
    }

    private void applyPose(@Nullable EmoteCatalog.Emote emote, float weight) {
        SkinGLRenderer r = mRenderer;
        if (r == null) return;
        if (emote == null) {
            r.mPoseLeftArmX = r.mPoseLeftArmZ = 0f;
            r.mPoseRightArmX = r.mPoseRightArmZ = 0f;
            r.mPoseHeadYaw = r.mPoseHeadPitch = 0f;
            r.mPoseTorsoZ = r.mPoseTorsoX = 0f;
            r.mPoseLeftLegX = r.mPoseRightLegX = 0f;
            r.mPoseBobY = 0f;
            return;
        }
        r.mPoseLeftArmX = emote.armLX * weight;
        r.mPoseLeftArmZ = emote.armLZ * weight;
        r.mPoseRightArmX = emote.armRX * weight;
        r.mPoseRightArmZ = emote.armRZ * weight;
        r.mPoseHeadYaw = emote.headYaw * weight;
        r.mPoseHeadPitch = emote.headPitch * weight;
        r.mPoseTorsoZ = emote.torsoZ * weight;
        r.mPoseTorsoX = emote.torsoX * weight;
        r.mPoseLeftLegX = emote.legLX * weight;
        r.mPoseRightLegX = emote.legRX * weight;
        r.mPoseBobY = emote.bobY * weight;
    }

    // ---------------------------------------------------------------------
    // Keybinds
    // ---------------------------------------------------------------------

    private void refreshBindLabels() {
        mBindEmotes.setText("EMOTES  [" + WardrobeStore.keyLabel(
                WardrobeStore.getBind(this, WardrobeStore.BIND_EMOTES)) + "]");
        mBindCosmetics.setText("LOOKS  [" + WardrobeStore.keyLabel(
                WardrobeStore.getBind(this, WardrobeStore.BIND_COSMETICS)) + "]");
    }

    private void promptBind(String bindName, TextView chip) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Bind a key")
                .setMessage("Press any key, or Cancel to keep the current bind.")
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN) return true;
            if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_ESCAPE) {
                d.dismiss();
                return true;
            }
            WardrobeStore.setBind(this, bindName, keyCode);
            refreshBindLabels();
            UiMotion.popIn(chip);
            d.dismiss();
            return true;
        });
        dialog.show();
    }

    // ---------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------

    private final Runnable mAutoRotateTick = new Runnable() {
        @Override
        public void run() {
            if (mPreview == null || mRenderer == null || !mRenderer.mAutoRotate) return;
            mPreview.requestRender();
            mPreview.postDelayed(this, 32L);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        if (mPreview != null) mPreview.onResume();
        if (mPreview != null) mPreview.post(mAutoRotateTick);
    }

    @Override
    protected void onPause() {
        if (mPreview != null) {
            mPreview.removeCallbacks(mAutoRotateTick);
            mPreview.onPause();
        }
        if (mEmoteAnimator != null) mEmoteAnimator.cancel();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (mRenderer != null) mRenderer.onPause();
        super.onDestroy();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
