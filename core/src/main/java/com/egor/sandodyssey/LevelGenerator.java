package com.egor.sandodyssey;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.egor.sandodyssey.utils.Constants;

public class LevelGenerator {

    private World world;
    private Body groundBody;

    private Array<Vector2[]> groundPieces = new Array<>();
    private Array<Body> coins = new Array<>();
    private Array<Body> rocks = new Array<>();


    private Array<Vector2> anchorPoints = new Array<>();
    private float lastAnchorX = 0f;
    private float lastAnchorY = 15f;


    private float currentSlope = 0f;


    private enum TerrainState { FLAT, GENTLE_DOWN, STEEP_DOWN }
    private TerrainState currentState = TerrainState.FLAT;
    private int segmentsInCurrentState = 0;

    public LevelGenerator(World world) {
        this.world = world;

        BodyDef bodyDef = new BodyDef();
        bodyDef.type = BodyDef.BodyType.StaticBody;
        this.groundBody = world.createBody(bodyDef);


        anchorPoints.add(new Vector2(-20, 15));
        anchorPoints.add(new Vector2(0, 15));
        anchorPoints.add(new Vector2(40, 15));
        lastAnchorX = 40;


        for(int i = 0; i < 8; i++) {
            generateNextAnchor();
        }
    }

    private void generateNextAnchor() {

        if (segmentsInCurrentState <= 0) {

            float r = MathUtils.random();
            if (currentState == TerrainState.STEEP_DOWN) {

                currentState = TerrainState.GENTLE_DOWN;
                segmentsInCurrentState = MathUtils.random(2, 4);
            } else {

                if (r < 0.4f) currentState = TerrainState.STEEP_DOWN;
                else if (r < 0.8f) currentState = TerrainState.GENTLE_DOWN;
                else currentState = TerrainState.FLAT;

                segmentsInCurrentState = MathUtils.random(3, 6);
            }
        }
        segmentsInCurrentState--;


        float targetSlope = 0f;
        switch (currentState) {
            case FLAT: targetSlope = -0.05f; break;
            case GENTLE_DOWN: targetSlope = -0.25f; break;
            case STEEP_DOWN: targetSlope = -0.65f; break;
        }



        currentSlope = MathUtils.lerp(currentSlope, targetSlope, 0.5f);


        float distance = MathUtils.random(30f, 60f);

        float heightChange = currentSlope * distance;

        lastAnchorX += distance;
        lastAnchorY += heightChange;

        anchorPoints.add(new Vector2(lastAnchorX, lastAnchorY));
    }

    private float getInterpolatedHeight(float x) {
        while (anchorPoints.size < 4 && x > anchorPoints.get(0).x) generateNextAnchor();
        while (anchorPoints.size > 2 && x > anchorPoints.get(1).x) anchorPoints.removeIndex(0);

        Vector2 p0 = anchorPoints.get(0);
        Vector2 p1 = anchorPoints.get(1);



        if (x >= p1.x) return p1.y;
        if (x < p0.x) return p0.y;

        float t = (x - p0.x) / (p1.x - p0.x);

        float ft = t * MathUtils.PI;
        float f = (1 - MathUtils.cos(ft)) * 0.5f;

        return p0.y * (1 - f) + p1.y * f;
    }

    public void generateSegment(float startX, float endX) {
        int segments = (int) ((endX - startX) / 2.0f);
        Vector2[] vertices = new Vector2[segments + 1];


        boolean isSteep = currentSlope < -0.4f;

        for (int i = 0; i <= segments; i++) {
            float x = startX + i * 2.0f;
            float y = getInterpolatedHeight(x);
            vertices[i] = new Vector2(x, y);


            if (i % 10 == 0 && MathUtils.randomBoolean(0.3f)) {
                createCoinArc(x, y + 2.0f);
            }


            if (!isSteep && MathUtils.randomBoolean(0.01f)) {
                createRock(x, y);
            }
        }

        ChainShape chain = new ChainShape();
        chain.createChain(vertices);
        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = chain;
        fixtureDef.friction = 0.0f;
        fixtureDef.restitution = 0.0f;
        fixtureDef.filter.categoryBits = Constants.BIT_GROUND;
        fixtureDef.filter.maskBits = -1;

        groundBody.createFixture(fixtureDef).setUserData("GROUND");
        chain.dispose();
        groundPieces.add(vertices);
    }

    private void createCoinArc(float startX, float startY) {
        float arcWidth = 15f;
        int count = 5;

        for (int i = 0; i < count; i++) {
            float t = (float)i / (count - 1);
            float cx = startX + t * arcWidth;

            float cy = startY + MathUtils.sin(t * MathUtils.PI) * 3.0f;

            cy += t * (currentSlope * arcWidth);

            createCoin(cx, cy);
        }
    }





    private void createCoin(float x, float y) {
        BodyDef bd = new BodyDef(); bd.position.set(x, y); bd.type = BodyDef.BodyType.StaticBody;
        Body b = world.createBody(bd);
        CircleShape cs = new CircleShape(); cs.setRadius(0.5f);
        FixtureDef fd = new FixtureDef(); fd.shape = cs; fd.isSensor = true;
        fd.filter.categoryBits = Constants.BIT_COIN; fd.filter.maskBits = Constants.BIT_PLAYER;
        b.createFixture(fd).setUserData("COIN"); cs.dispose(); coins.add(b);
    }

    private void createRock(float x, float y) {
        BodyDef bd = new BodyDef(); bd.position.set(x, y + 0.5f); bd.type = BodyDef.BodyType.StaticBody;
        Body b = world.createBody(bd);
        PolygonShape poly = new PolygonShape(); poly.set(new float[]{-1.0f, 0, 1.0f, 0, -0.2f, 1.2f});
        FixtureDef fd = new FixtureDef(); fd.shape = poly;
        fd.filter.categoryBits = Constants.BIT_ROCK; fd.filter.maskBits = Constants.BIT_PLAYER;
        b.createFixture(fd).setUserData("ROCK"); poly.dispose(); rocks.add(b);
    }

    public void removeCoinBody(Body body) { coins.removeValue(body, true); }

    public void render(ShapeRenderer shapeRenderer) {
        shapeRenderer.setColor(Constants.SAND_COLOR);
        for (Vector2[] piece : groundPieces) {
            for (int i = 0; i < piece.length - 1; i++) {
                Vector2 p1 = piece[i];
                Vector2 p2 = piece[i+1];
                float deep = -2000f;
                shapeRenderer.triangle(p1.x, deep, p1.x, p1.y, p2.x, deep);
                shapeRenderer.triangle(p2.x, deep, p1.x, p1.y, p2.x, p2.y);
            }
        }
        shapeRenderer.setColor(Color.GOLD);
        for (Body coin : coins) shapeRenderer.circle(coin.getPosition().x, coin.getPosition().y, 0.5f);
        shapeRenderer.setColor(Color.DARK_GRAY);
        for (Body rock : rocks) {
            Vector2 p = rock.getPosition();
            shapeRenderer.triangle(p.x - 1f, p.y, p.x + 1f, p.y, p.x, p.y + 1.2f);
        }
    }
}
