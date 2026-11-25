package edu.hitsz.application;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import com.example.aircraftwarandroid.R;

import edu.hitsz.aircraft.*;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.prop.*;

import java.util.HashMap;
import java.util.Map;

/** Android asset-backed image registry used by the migrated Java model. */
public final class ImageManager {
    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();
    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap HERO_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ElITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_IMAGE;
    public static Bitmap ACE_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap PROP_BLOOD_IMAGE;
    public static Bitmap PROP_BULLET_IMAGE;
    public static Bitmap PROP_BULLETPLUS_IMAGE;
    public static Bitmap PROP_BOMB_IMAGE;
    public static Bitmap PROP_FREEZE_IMAGE;

    private ImageManager() {
    }

    public static void init(Context context) {
        if (HERO_IMAGE != null) return;
        Context appContext = context.getApplicationContext();
        BACKGROUND_IMAGE = BitmapFactory.decodeResource(appContext.getResources(), R.drawable.bg);
        HERO_IMAGE = decode(appContext, R.drawable.hero, 92);
        MOB_ENEMY_IMAGE = decode(appContext, R.drawable.mob, 56);
        ElITE_ENEMY_IMAGE = decode(appContext, R.drawable.elite, 66);
        ELITE_PLUS_ENEMY_IMAGE = decode(appContext, R.drawable.elite_plus, 68);
        ACE_ENEMY_IMAGE = decode(appContext, R.drawable.elite_pro, 76);
        BOSS_ENEMY_IMAGE = decode(appContext, R.drawable.boss, 108);
        HERO_BULLET_IMAGE = decode(appContext, R.drawable.bullet_hero, 12);
        ENEMY_BULLET_IMAGE = decode(appContext, R.drawable.bullet_enemy, 14);
        PROP_BLOOD_IMAGE = decode(appContext, R.drawable.prop_blood, 44);
        PROP_BULLET_IMAGE = decode(appContext, R.drawable.prop_bullet, 44);
        PROP_BULLETPLUS_IMAGE = decode(appContext, R.drawable.prop_bullet_plus, 44);
        PROP_BOMB_IMAGE = decode(appContext, R.drawable.prop_bomb, 44);
        PROP_FREEZE_IMAGE = decode(appContext, R.drawable.prop_freeze, 44);
        CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(), ElITE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(ElitePlusEnemy.class.getName(), ELITE_PLUS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(AceEnemy.class.getName(), ACE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BloodProp.class.getName(), PROP_BLOOD_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FireProp.class.getName(), PROP_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(SuperFireProp.class.getName(), PROP_BULLETPLUS_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BombProp.class.getName(), PROP_BOMB_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FreezeProp.class.getName(), PROP_FREEZE_IMAGE);
    }

    static void initHolder() {
        if (HERO_IMAGE == null) {
            throw new IllegalStateException("ImageManager.init(context) must be called before creating game objects");
        }
    }

    private static Bitmap decode(Context context, int resourceId, int logicalWidth) {
        Bitmap bitmap = BitmapFactory.decodeResource(context.getResources(), resourceId);
        if (bitmap == null) throw new IllegalStateException("Unable to decode drawable " + resourceId);
        int logicalHeight = Math.max(1, Math.round(bitmap.getHeight() * logicalWidth / (float) bitmap.getWidth()));
        return Bitmap.createScaledBitmap(bitmap, logicalWidth, logicalHeight, true);
    }

    public static Bitmap get(String className) { return CLASSNAME_IMAGE_MAP.get(className); }
    public static Bitmap get(Object object) { return object == null ? null : get(object.getClass().getName()); }

    public static void setBackgroundByDifficulty(String difficulty) {
        // Difficulty-specific background switching is deferred with the difficulty screen.
    }
}
