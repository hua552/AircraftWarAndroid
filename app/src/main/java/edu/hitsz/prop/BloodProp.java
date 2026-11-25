package edu.hitsz.prop;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.basic.AbstractFlyingObject;
import java.util.List;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public class BloodProp extends AbstractProp {
    private int count=100;
    public BloodProp(int locationX, int locationY, int speedX, int speedY) {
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

    @Override
    public void activate(HeroAircraft heroAircraft){
        heroAircraft.decreaseHp(-10);
    }
}


