package edu.hitsz.aircraft;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public class MobEnemyFactory implements EnemyFactory{
    @Override
    public  Abstractenenmy CreateEnemy (int locationX, int locationY, int speedX, int speedY,int hp){
        return new MobEnemy(locationX, locationY, speedX, speedY,hp);
    }
}


