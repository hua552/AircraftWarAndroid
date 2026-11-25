package edu.hitsz.strategy;

import java.util.List;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;

public interface FlyingStrategy {
    List<BaseBullet> execute(AbstractAircraft aircraft,int num,int power,int direction);
}
