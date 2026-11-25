package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import java.util.List;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public interface EnemyFactory {

    public  Abstractenenmy CreateEnemy (int locationX, int locationY, int speedX, int speedY,int hp);
}


