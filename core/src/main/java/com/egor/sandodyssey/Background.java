package com.egor.sandodyssey;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;

public class Background {

    private Color colorLayer1 = new Color(0.9f, 0.8f, 0.6f, 1f);
    private Color colorLayer2 = new Color(0.8f, 0.7f, 0.5f, 1f);
    private Color colorLayer3 = new Color(0.7f, 0.6f, 0.4f, 1f);

    public void render(ShapeRenderer sr, OrthographicCamera cam) {
        float camX = cam.position.x;
        float camY = cam.position.y;
        float width = cam.viewportWidth;
        float height = cam.viewportHeight;


        float sunX = camX + width * 0.35f;
        float sunY = camY + height * 0.3f;

        Gdx.gl.glEnable(GL20.GL_BLEND);

        sr.setColor(1f, 0.8f, 0.2f, 0.3f);
        sr.circle(sunX, sunY, 150);

        sr.setColor(1f, 0.9f, 0.5f, 0.6f);
        sr.circle(sunX, sunY, 60);





        drawSmoothMountainLayer(sr, camX, camY - 250, width, 0.0f, 400, 700f, colorLayer1);
        drawSmoothMountainLayer(sr, camX, camY - 300, width, 0.05f, 250, 500f, colorLayer2);
        drawSmoothMountainLayer(sr, camX, camY - 350, width, 0.1f, 150, 300f, colorLayer3);
    }

    private void drawSmoothMountainLayer(ShapeRenderer sr, float camX, float baseY, float screenWidth, float scrollRatio, float heightAmp, float waveLength, Color color) {
        sr.setColor(color);

        float startX = camX - screenWidth / 2;
        float endX = camX + screenWidth / 2;


        float step = 5f;

        for (float x = startX; x < endX + step; x += step) {




            float noiseX = (x - camX) + (camX * scrollRatio);

            float y1 = getMountainHeight(noiseX, baseY, heightAmp, waveLength);
            float y2 = getMountainHeight(noiseX + step, baseY, heightAmp, waveLength);

            float bottom = baseY - 450;

            sr.triangle(x, bottom, x, y1, x + step, bottom);
            sr.triangle(x + step, bottom, x, y1, x + step, y2);
        }
    }

    private float getMountainHeight(float x, float base, float amp, float waveLen) {
        float h = MathUtils.sin(x / waveLen) * amp;

        h += MathUtils.cos(x / (waveLen * 0.45f)) * (amp * 0.3f);

        h += MathUtils.sin(x / (waveLen * 3.0f)) * (amp * 0.2f);
        return base + Math.abs(h);
    }
}
