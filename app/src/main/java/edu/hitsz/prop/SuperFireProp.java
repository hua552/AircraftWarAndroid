package edu.hitsz.prop;

import edu.hitsz.strategy.CircularBulletStrategy;
import edu.hitsz.aircraft.HeroAircraft;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public class SuperFireProp extends AbstractProp {

    private int count=100;

    public SuperFireProp(int locationX, int locationY, int speedX, int speedY) {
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
        heroAircraft.setStrategy(new CircularBulletStrategy());
        Thread resetThread = new Thread(new StrategyResetTask(heroAircraft, 8000L));
        resetThread.start();
    }
}

