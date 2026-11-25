package edu.hitsz.prop;

import edu.hitsz.aircraft.EnemyObserver;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.basic.AbstractFlyingObject;
import java.util.LinkedList;
import java.util.List;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public abstract class AbstractProp extends AbstractFlyingObject {

    protected final List<EnemyObserver> observers = new LinkedList<>();

    public AbstractProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    public void addObserver(EnemyObserver observer) {
        observers.add(observer);
    }

    public void removeObserver(EnemyObserver observer) {
        observers.remove(observer);
    }

    /**
     * 道具存在方法
     * @return
     *  时间到了消失
     */
    public abstract void active();
    public abstract void activate(HeroAircraft heroAircraft);
}   

