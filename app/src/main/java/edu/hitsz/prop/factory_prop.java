package edu.hitsz.prop;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import java.util.List;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public class factory_prop  {


    public factory_prop() {
    }
    public static AbstractProp produce_prop (String type,int locationX, int locationY, int speedX, int speedY) {
        switch (type) {

            case "BloodProp":
                return new BloodProp(locationX, locationY, speedX, speedY);
            case "BombProp":
                return new BombProp(locationX, locationY, speedX, speedY);
            case "FireProp":
                return new FireProp(locationX, locationY, speedX, speedY);
            case "FreezeProp":
                return new FreezeProp(locationX, locationY, speedX, speedY);
            case "SuperFireProp":
                return new SuperFireProp(locationX, locationY, speedX, speedY);
            default:
                throw new IllegalArgumentException();
        }
    }
}


