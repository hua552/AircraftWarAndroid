package edu.hitsz.prop;

import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.strategy.VerticalBulletStrategy;

public class StrategyResetTask implements Runnable {
    private final HeroAircraft heroAircraft;
    private final long delayMillis;

    public StrategyResetTask(HeroAircraft heroAircraft, long delayMillis) {
        this.heroAircraft = heroAircraft;
        this.delayMillis = delayMillis;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(delayMillis);
            heroAircraft.setStrategy(new VerticalBulletStrategy());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
