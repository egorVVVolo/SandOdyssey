package com.egor.sandodyssey;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.egor.sandodyssey.utils.Constants;

public class ParticleSystem {

    private class Particle {
        Vector2 pos = new Vector2();
        Vector2 vel = new Vector2();
        float life;
        float maxLife;
        float size;
        Color color;
    }

    private Array<Particle> particles = new Array<>();
    private Color dustColor = new Color(0.85f, 0.75f, 0.5f, 0.8f);

    public void update(float delta) {
        for (int i = particles.size - 1; i >= 0; i--) {
            Particle p = particles.get(i);
            p.life -= delta;

            p.pos.mulAdd(p.vel, delta);
            p.vel.y -= 15f * delta;
            p.vel.x *= 0.9f;

            if (p.life <= 0) {
                particles.removeIndex(i);
            }
        }
    }

    public void spawnImpact(Vector2 pos) {
        for (int i = 0; i < 30; i++) {
            spawnParticle(pos, 8f, 1.0f);
        }
    }


    public void spawnDust(Vector2 pos, Vector2 playerVelocity) {

        int count = (int)(playerVelocity.len() / 2f);

        for (int i = 0; i < count; i++) {

            float speed = playerVelocity.len();





            float baseAngle = playerVelocity.angleRad() + MathUtils.PI;
            float angle = baseAngle + MathUtils.random(-0.2f, 0.6f);

            float particleSpeed = MathUtils.random(2f, speed * 0.8f);

            Vector2 pVel = new Vector2(MathUtils.cos(angle), MathUtils.sin(angle)).scl(particleSpeed);

            spawnParticle(pos, pVel, MathUtils.random(0.4f, 1.2f));
        }
    }

    private void spawnParticle(Vector2 pos, float speedRange, float lifeTime) {
        float angle = MathUtils.random(0, MathUtils.PI2);
        Vector2 vel = new Vector2(MathUtils.cos(angle), MathUtils.sin(angle)).scl(MathUtils.random(1f, speedRange));
        spawnParticle(pos, vel, lifeTime);
    }

    private void spawnParticle(Vector2 pos, Vector2 vel, float lifeTime) {
        Particle p = new Particle();

        p.pos.set(pos).add(MathUtils.random(-0.3f, 0.1f), MathUtils.random(-0.3f, 0.1f));
        p.vel.set(vel);
        p.life = lifeTime;
        p.maxLife = lifeTime;
        p.size = MathUtils.random(0.1f, 0.25f);
        p.color = new Color(dustColor);
        p.color.mul(MathUtils.random(0.9f, 1.1f), MathUtils.random(0.9f, 1.1f), 1f, 1f);
        particles.add(p);
    }

    public void render(ShapeRenderer sr) {
        for (Particle p : particles) {
            float alpha = p.life / p.maxLife;
            sr.setColor(p.color.r, p.color.g, p.color.b, alpha * 0.7f);
            float s = p.size * Constants.PPM;
            sr.rect(p.pos.x * Constants.PPM, p.pos.y * Constants.PPM, s, s);
        }
    }
}
