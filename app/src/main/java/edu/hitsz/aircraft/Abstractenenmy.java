package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.prop.AbstractProp;
import edu.hitsz.prop.factory_prop;
/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public abstract class Abstractenenmy extends AbstractAircraft implements EnemyObserver {

    protected static final long ONE_SECOND = 1000L;

    public Abstractenenmy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
    }

    public void forward() {
        super.forward();

        // 判定 x 轴出界
        if (locationX <= 0 || locationX >= Main.WINDOW_WIDTH) {
            vanish();
        }

        // 判定 y 轴出界
        if (speedY > 0 && locationY >= Main.WINDOW_HEIGHT ) {
            // 向下飞行出界
            vanish();
        }else if (locationY <= 0){
            // 向上飞行出界
            vanish();
        }
    }
    public void forward_noover(){
        super.forward();

    }

    public AbstractProp drop_prop() {
        if (this instanceof MobEnemy) {
            return null;
        }
        double cal = Math.random();
        if (cal >= 0.8) {
            return null;
        }
        if (cal < 0.2) {
            return factory_prop.produce_prop("BloodProp", this.getLocationX(), this.getLocationY(), 0, 3);
        } else if (cal < 0.4) {
            return factory_prop.produce_prop("FireProp", this.getLocationX(), this.getLocationY(), 0, 3);
        } else if(cal<0.6){
            return factory_prop.produce_prop("SuperFireProp", this.getLocationX(), this.getLocationY(), 0, 3);
        } else {
            return factory_prop.produce_prop("BombProp", this.getLocationX(), this.getLocationY(), 0, 3);
        }
    }

    protected void freezeForever() {
        pauseSpeedForever();
    }

    protected void freezeForSeconds(int seconds) {
        pauseSpeedFor(seconds * ONE_SECOND);
    }

    protected void slowDownForSeconds(int seconds) {
        int slowedSpeedX = speedX == 0 ? 0 : speedX / 2;
        int slowedSpeedY = speedY == 0 ? 0 : speedY / 2;
        if (slowedSpeedX == 0 && speedX != 0) {
            slowedSpeedX = speedX > 0 ? 1 : -1;
        }
        if (slowedSpeedY == 0 && speedY != 0) {
            slowedSpeedY = speedY > 0 ? 1 : -1;
        }
        int originalSpeedX = speedX;
        int originalSpeedY = speedY;
        setSpeed(slowedSpeedX, slowedSpeedY);
        new java.util.Timer("enemy-speed-restore", true).schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                if (!notValid()) {
                    setSpeed(originalSpeedX, originalSpeedY);
                }
            }
        }, seconds * ONE_SECOND);
    }

}
