package edu.hitsz.application;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.Abstractenenmy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.BloodProp;
import edu.hitsz.prop.FireProp;
import edu.hitsz.prop.FreezeProp;
import edu.hitsz.prop.SuperFireProp;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;

/** Android game loop facade that reuses the migrated Java model classes. */
public final class AndroidGameEngine {
    public enum SoundEffect { BULLET_HIT, GET_SUPPLY, BOMB_EXPLOSION, GAME_OVER }

    private final DifficultyRules difficulty;
    private final Consumer<SoundEffect> sound;
    public static final int TICK_MILLIS = DifficultyRules.TICK_MILLIS;
    private final HeroAircraft hero;
    private final List<AbstractAircraft> enemies = new ArrayList<>();
    private final List<BaseBullet> heroBullets = new ArrayList<>();
    private final List<BaseBullet> enemyBullets = new ArrayList<>();
    private final List<AbstractProp> props = new ArrayList<>();
    private int tick;
    private int score;
    private int spawnCount;
    private int spawnTicks;
    private int heroShootTicks;
    private int enemyShootTicks;

    public AndroidGameEngine(DifficultyRules difficulty, Consumer<SoundEffect> sound) {
        ImageManager.initHolder();
        this.difficulty = difficulty;
        this.sound = sound;
        difficulty.initDifficulty();
        hero = new HeroAircraft(Main.WINDOW_WIDTH / 2, Main.WINDOW_HEIGHT - 80, 0, 0, 100);
    }

    public void update() {
        if (hero.getHp() <= 0) return;
        tick++;
        difficulty.update(tick, score);
        if (++spawnTicks >= difficulty.getEnemySpawnCycle()) {
            spawnTicks = 0;
            if (enemies.size() < difficulty.getEnemyMaxNumber()) spawnEnemy();
        }
        if (++heroShootTicks >= difficulty.getHeroShootCycle()) {
            heroShootTicks = 0;
            heroBullets.addAll(hero.shoot());
        }
        if (++enemyShootTicks >= difficulty.getEnemyShootCycle()) {
            enemyShootTicks = 0;
            for (AbstractAircraft enemy : enemies) enemyBullets.addAll(enemy.shoot());
        }
        enemies.forEach(AbstractAircraft::forward);
        heroBullets.forEach(BaseBullet::forward);
        enemyBullets.forEach(BaseBullet::forward);
        for (AbstractProp prop : props) {
            prop.forward();
            prop.active();
        }
        collide();
        removeInvalid(heroBullets);
        removeInvalid(enemyBullets);
        removeInvalid(enemies);
        removeInvalid(props);
        if (hero.getHp() <= 0) sound.accept(SoundEffect.GAME_OVER);
    }

    public void setPlayfieldHeight(int height) {
        Main.WINDOW_HEIGHT = Math.max(height, 768);
        hero.setLocation(Main.WINDOW_WIDTH / 2, Main.WINDOW_HEIGHT - hero.getHeight());
    }

    private void spawnEnemy() {
        boolean special = ++spawnCount >= difficulty.enemycountMAX;
        if (special) spawnCount = 0;
        enemies.add(difficulty.spawn(special, hasBoss()));
    }

    public boolean hasBoss() {
        for (AbstractAircraft enemy : enemies) if (enemy instanceof BossEnemy) return true;
        return false;
    }

    private void collide() {
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) continue;
            for (AbstractAircraft enemy : enemies) {
                if (!enemy.notValid() && enemy.crash(bullet)) {
                    sound.accept(SoundEffect.BULLET_HIT);
                    enemy.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemy.notValid()) {
                        score += 10;
                        AbstractProp dropped = ((Abstractenenmy) enemy).drop_prop();
                        if (dropped != null) props.add(dropped);
                    }
                    break;
                }
            }
        }
        for (BaseBullet bullet : enemyBullets) {
            if (!bullet.notValid() && hero.crash(bullet)) {
                sound.accept(SoundEffect.BULLET_HIT);
                hero.decreaseHp(bullet.getPower());
                bullet.vanish();
            }
        }
        for (AbstractAircraft enemy : enemies) {
            if (!enemy.notValid() && (enemy.crash(hero) || hero.crash(enemy))) {
                enemy.vanish();
                hero.decreaseHp(Integer.MAX_VALUE);
            }
        }
        for (AbstractProp prop : props) {
            if (!prop.notValid() && (prop.crash(hero) || hero.crash(prop))) {
                sound.accept(prop instanceof BombProp ? SoundEffect.BOMB_EXPLOSION : SoundEffect.GET_SUPPLY);
                if (prop instanceof BombProp || prop instanceof FreezeProp) {
                    for (AbstractAircraft enemy : enemies) {
                        if (enemy instanceof Abstractenenmy) prop.addObserver((Abstractenenmy) enemy);
                    }
                }
                if (prop instanceof BombProp) {
                    prop.activate(hero);
                    for (BaseBullet bullet : enemyBullets) bullet.vanish();
                } else if (prop instanceof FreezeProp) {
                    prop.activate(hero);
                    for (BaseBullet bullet : enemyBullets) bullet.pauseSpeedFor(5000);
                } else if (prop instanceof BloodProp || prop instanceof FireProp || prop instanceof SuperFireProp) {
                    prop.activate(hero);
                }
                prop.vanish();
            }
        }
    }

    private static <T extends edu.hitsz.basic.AbstractFlyingObject> void removeInvalid(List<T> objects) {
        Iterator<T> iterator = objects.iterator();
        while (iterator.hasNext()) if (iterator.next().notValid()) iterator.remove();
    }

    public HeroAircraft getHero() { return hero; }
    public List<AbstractAircraft> getEnemies() { return enemies; }
    public List<BaseBullet> getHeroBullets() { return heroBullets; }
    public List<BaseBullet> getEnemyBullets() { return enemyBullets; }
    public List<AbstractProp> getProps() { return props; }
    public int getScore() { return score; }
}
