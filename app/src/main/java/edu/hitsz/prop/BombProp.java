package edu.hitsz.prop;

import edu.hitsz.aircraft.EnemyObserver;
import edu.hitsz.aircraft.HeroAircraft;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public class BombProp extends AbstractProp {

    private int count=100;

    public BombProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }


    /**
     * 道具存在方法
     * @return
     *  时间到了消失
     */
    public  void active(){
        if(count==0){
            vanish();
            return;
        }
        count--;
    };
    public void activate(HeroAircraft heroAircraft){
        System.out.println("BOMB");
        for (EnemyObserver observer : observers) {
            observer.onBomb();
        }
    }
}

