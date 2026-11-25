package edu.hitsz.strategy;

import java.util.LinkedList;
import java.util.List;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.application.ImageManager;
public class ScatterBulletStrategy implements FlyingStrategy {
    @Override
    public List<BaseBullet>  execute(AbstractAircraft aircraft,int num,int power,int direction){
        List<BaseBullet> res = new LinkedList<>();
        int x = aircraft.getLocationX();
        int y = aircraft.getLocationY() + direction*2;
        int speedX = -2;
        int speedY = aircraft.getSpeedY() + direction*3;
        BaseBullet bullet;
        int shootnum=3;    
        if(aircraft.getImage()==ImageManager.HERO_IMAGE){
            for(int i=0; i<shootnum; i++){
                // 子弹发射位置相对飞机位置向前偏移
                // 多个子弹横向分散
                bullet = new HeroBullet(x + (i*2 - shootnum + 1)*10, y, speedX, speedY, power);
                speedX+=2;
                res.add(bullet);
            }
            return res;
        }else{
            for(int i=0; i<shootnum; i++){
                // 子弹发射位置相对飞机位置向前偏移
                // 多个子弹横向分散
                bullet = new EnemyBullet(x + (i*2 - shootnum + 1)*10, y, speedX, speedY, power);
                speedX+=2;
                res.add(bullet);
            }
            return res;
        }
    }
}
