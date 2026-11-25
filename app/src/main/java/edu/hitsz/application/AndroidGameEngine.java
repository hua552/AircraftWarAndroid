package edu.hitsz.application;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.Abstractenenmy;
import edu.hitsz.aircraft.AceEnemyFactory;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.BossEnemyFactory;
import edu.hitsz.aircraft.EliteEnemyFactory;
import edu.hitsz.aircraft.ElitePlusEnemyFactory;
import edu.hitsz.aircraft.EnemyFactory;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.MobEnemyFactory;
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

/** Android game loop facade that reuses the migrated Java model classes. */
public final class AndroidGameEngine {
    private final HeroAircraft hero;
    private final List<AbstractAircraft> enemies = new ArrayList<>();
    private final List<BaseBullet> heroBullets = new ArrayList<>();
    private final List<BaseBullet> enemyBullets = new ArrayList<>();
    private final List<AbstractProp> props = new ArrayList<>();
    private int tick;
    private int score;
    private int spawnCount;

    public AndroidGameEngine() {
        ImageManager.initHolder();
        hero = HeroAircraft.getinstance();
        hero.setLocation(Main.WINDOW_WIDTH / 2, Main.WINDOW_HEIGHT - 80);
    }

    public void update() {
        tick++;
        if (tick % 35 == 0 && enemies.size() < 6) spawnEnemy();
        if (tick % 12 == 0) heroBullets.addAll(hero.shoot());
        if (tick % 70 == 0) {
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
    }

    public void setPlayfieldHeight(int height) {
        Main.WINDOW_HEIGHT = Math.max(height, 768);
        hero.setLocation(Main.WINDOW_WIDTH / 2, Main.WINDOW_HEIGHT - hero.getHeight());
    }

    private void spawnEnemy() {
        spawnCount++;
        int x = 45 + (int) (Math.random() * (Main.WINDOW_WIDTH - 90));
        int kind = spawnCount % 8;
        EnemyFactory factory;
        int hp;
        int speed;
        if (kind == 2) {
            factory = new EliteEnemyFactory(); hp = 60; speed = 4;
        } else if (kind == 3) {
            factory = new ElitePlusEnemyFactory(); hp = 90; speed = 4;
        } else if (kind == 4) {
            factory = new AceEnemyFactory(); hp = 150; speed = 3;
        } else if (kind == 0 && !hasBoss()) {
            factory = new BossEnemyFactory(); hp = 600; speed = 2;
        } else {
            factory = new MobEnemyFactory(); hp = 30; speed = 4;
        }
        enemies.add(factory.CreateEnemy(x, 30, 0, speed, hp));
    }

    private boolean hasBoss() {
        for (AbstractAircraft enemy : enemies) if (enemy instanceof BossEnemy) return true;
        return false;
    }

    private void collide() {
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) continue;
            for (AbstractAircraft enemy : enemies) {
                if (!enemy.notValid() && enemy.crash(bullet)) {
                    enemy.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemy.notValid()) {
                        score += enemy instanceof BossEnemy ? 100 : 10;
                        AbstractProp dropped = ((Abstractenenmy) enemy).drop_prop();
                        if (dropped != null) props.add(dropped);
                    }
                }
            }
        }
        for (BaseBullet bullet : enemyBullets) {
            if (!bullet.notValid() && hero.crash(bullet)) {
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
