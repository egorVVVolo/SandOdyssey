package com.egor.sandodyssey;


import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.egor.sandodyssey.utils.Constants;

public class GameScreen extends ScreenAdapter {


    private World world;
    private OrthographicCamera camera, backgroundCamera, uiCamera;
    private SpriteBatch batch;
    private ShapeRenderer shapeRenderer;
    private BitmapFont font;
    private LevelGenerator levelGenerator;
    private Player player;
    private Background background;
    private ParticleSystem particleSystem;
    private float lastGeneratedX = 0;
    private int score = 0;
    private Array<Body> bodiesToDestroy = new Array<>();


    private int groundContacts = 0;

    @Override
    public void show() {
        world = new World(new Vector2(0, -20f), true);

        world.setContactListener(new ContactListener() {
            @Override
            public void beginContact(Contact contact) {
                Fixture fa = contact.getFixtureA();
                Fixture fb = contact.getFixtureB();


                if (isContact(fa, fb, "PLAYER", "GROUND")) {
                    groundContacts++;

                    if (player != null && player.getVelocity().y < -5) {
                        particleSystem.spawnImpact(player.getPosition());
                    }
                }


                Fixture coin = getFixtureByUserData(fa, fb, "COIN");
                if (coin != null) {
                    Body coinBody = coin.getBody();
                    if (!bodiesToDestroy.contains(coinBody, true)) {
                        bodiesToDestroy.add(coinBody);
                        score += 10;
                    }
                }


                if (isContact(fa, fb, "PLAYER", "ROCK")) {
                    player.stopPlayer();
                    particleSystem.spawnImpact(player.getPosition());
                }
            }

            @Override
            public void endContact(Contact contact) {
                Fixture fa = contact.getFixtureA();
                Fixture fb = contact.getFixtureB();

                if (isContact(fa, fb, "PLAYER", "GROUND")) {
                    groundContacts--;
                }
            }

            @Override public void preSolve(Contact contact, Manifold oldManifold) {}
            @Override public void postSolve(Contact contact, ContactImpulse impulse) {}
        });


        batch = new SpriteBatch();
        shapeRenderer = new ShapeRenderer();
        background = new Background();
        particleSystem = new ParticleSystem();

        camera = new OrthographicCamera();
        camera.setToOrtho(false, Constants.VIEWPORT_WIDTH, Constants.VIEWPORT_HEIGHT);
        backgroundCamera = new OrthographicCamera();
        backgroundCamera.setToOrtho(false, Constants.VIEWPORT_WIDTH, Constants.VIEWPORT_HEIGHT);
        uiCamera = new OrthographicCamera();
        uiCamera.setToOrtho(false, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        font = new BitmapFont(); font.getData().setScale(2f);

        levelGenerator = new LevelGenerator(world);
        generateLevelSegment();
        generateLevelSegment();

        player = new Player(world, 0, 18);
    }



    private void generateLevelSegment() {
        float segmentLength = 50f;
        float nextX = lastGeneratedX + segmentLength;
        levelGenerator.generateSegment(lastGeneratedX, nextX);
        lastGeneratedX = nextX;
    }

    private boolean isContact(Fixture a, Fixture b, String type1, String type2) {
        if (a.getUserData() == null || b.getUserData() == null) return false;
        Object ua = a.getUserData(); Object ub = b.getUserData();
        return (ua.equals(type1) && ub.equals(type2)) || (ua.equals(type2) && ub.equals(type1));
    }

    private Fixture getFixtureByUserData(Fixture a, Fixture b, String type) {
        if (a.getUserData() != null && a.getUserData().equals(type)) return a;
        if (b.getUserData() != null && b.getUserData().equals(type)) return b;
        return null;
    }

    @Override
    public void render(float delta) {



        update(delta);

        Gdx.gl.glClearColor(0.95f, 0.9f, 0.7f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapeRenderer.setProjectionMatrix(backgroundCamera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        background.render(shapeRenderer, backgroundCamera);
        shapeRenderer.end();

        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        levelGenerator.render(shapeRenderer);
        player.drawTrail(shapeRenderer);
        particleSystem.render(shapeRenderer);
        shapeRenderer.end();

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        player.render(batch);
        batch.end();

        batch.setProjectionMatrix(uiCamera.combined);
        batch.begin();
        font.draw(batch, "Score: " + score, 20, Gdx.graphics.getHeight() - 20);
        if(!player.isActive) font.draw(batch, "TAP TO RESTART", Gdx.graphics.getWidth()/2f - 100, Gdx.graphics.getHeight()/2f);
        batch.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void update(float delta) {
        if (!player.isActive && Gdx.input.justTouched()) {
            ((com.badlogic.gdx.Game)Gdx.app.getApplicationListener()).setScreen(new GameScreen());
            return;
        }

        for (Body b : bodiesToDestroy) {
            levelGenerator.removeCoinBody(b);
            world.destroyBody(b);
        }
        bodiesToDestroy.clear();


        boolean isOnGround = groundContacts > 0;
        player.update(delta, isOnGround);

        particleSystem.update(delta);
        if (Math.abs(player.getVelocity().x) > 15f && isOnGround) {
            particleSystem.spawnDust(player.getPosition(), player.getVelocity());
        }

        world.step(1 / 60f, 6, 2);
        updateCamera(delta);

        if (camera.position.x + camera.viewportWidth * camera.zoom > lastGeneratedX) {
            generateLevelSegment();
        }
    }


    private void updateCamera(float delta) {
        if (player.getBody() == null) return;
        Vector2 playerPos = player.getPosition();
        float speed = player.getVelocity().len();
        float speedRatio = MathUtils.clamp((speed - 10f) / 15f, 0f, 1f);
        float targetZoom = 1.0f + speedRatio * 0.7f;

        float targetX = playerPos.x + (camera.viewportWidth * camera.zoom * 0.3f);
        float targetY = playerPos.y + (camera.viewportHeight * camera.zoom * 0.05f);

        camera.zoom = MathUtils.lerp(camera.zoom, targetZoom, 1.5f * delta);
        camera.position.x = MathUtils.lerp(camera.position.x, targetX, 5.0f * delta);
        camera.position.y = MathUtils.lerp(camera.position.y, targetY, 3.0f * delta);


        if (camera.position.y < playerPos.y - 10) camera.position.y = playerPos.y - 10;

        camera.update();
        backgroundCamera.position.x = camera.position.x;
        backgroundCamera.position.y = camera.position.y;
        backgroundCamera.update();
    }
}
