package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.strategy.CircularBulletStrategy;
import edu.hitsz.strategy.FlyingStrategy;

import java.util.List;

/**
 * 精英敌机

 * @author hitsz
 */
public class BossEnemy extends Abstractenenmy {
    private FlyingStrategy strategy = new CircularBulletStrategy();

    // 每次射击发射子弹数量（环形策略内部固定 20 发）
    private int shootNum = 20;
    // 子弹射击方向 (向上发射：-1，向下发射：1)
    private int direction = 1;
    // 子弹威力
    private int power = 10;


    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        setStrategy(strategy);
    }

    // @Override
    // public void forward() {
    //     super.forward();
    //     // 判定 y 轴向下飞行出界
    //     if (locationY >= Main.WINDOW_HEIGHT ) {
    //         vanish();
    //     }
    // }

    @Override
    public List<BaseBullet> shoot() {
        return executeStrategy(shootNum, power, direction);
    }

    @Override
    public void forward() {
        super.forward_noover();
        // 判定 y 轴出界
        if (speedY > 0 && locationY >= Main.WINDOW_HEIGHT ) {
            // 向下飞行出界
            vanish();
        } else if (locationY <= 0) {
            // 向上飞行出界
            vanish();
        }
    }

    @Override
    public void onBomb() {
        // Boss is not affected by bomb props.
    }

    @Override
    public void onFreeze() {
        // Boss is not affected by freeze props.
    }

}
