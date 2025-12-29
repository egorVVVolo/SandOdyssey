package com.egor.sandodyssey;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.egor.sandodyssey.utils.Constants;

public class Player {


    private Body body;
    private World world;
    private Texture texture;
    private TextureRegion textureRegion;

    private static final float RADIUS = 0.4f;


    private static final float BASE_SPEED = 14f;


    private static final float SLOPE_BONUS_SPEED = 1.0f;


    private static final float BOOST_SPEED = 1.5f;

    private static final float JUMP_FORCE = 8f;
    private static final float AIR_SPIN_SPEED = 360f;
    private static final float GROUND_STICK_FORCE = -10f;


    public boolean isActive = true;
    private boolean isGrounded = false;
    private float boostTimer = 0f;
    private float disableMagnetTimer = 0f;


    private float totalRotationInAir = 0f;
    private float prevAngle = 0f;


    private Array<Vector2> trailPoints = new Array<>();
    private static final int MAX_TRAIL_LENGTH = 50;


    private final Vector2 groundNormal = new Vector2(0, 1);
    private boolean hasGroundNormal = false;
    private final RayCastCallback rayCastCallback;

    public Player(World world, float x, float y) {
        this.world = world;
        texture = createProceduralTexture();
        textureRegion = new TextureRegion(texture);

        rayCastCallback = (fixture, point, normal, fraction) -> {
            if ((fixture.getFilterData().categoryBits & Constants.BIT_GROUND) != 0) {
                groundNormal.set(normal);
                hasGroundNormal = true;
                return fraction;
            }
            return -1;
        };

        createBody(x, y);
    }

    private void createBody(float x, float y) {
        BodyDef def = new BodyDef();
        def.type = BodyDef.BodyType.DynamicBody;
        def.position.set(x, y);
        def.fixedRotation = false;
        body = world.createBody(def);

        CircleShape shape = new CircleShape();
        shape.setRadius(RADIUS);

        FixtureDef fixtureDef = new FixtureDef();
        fixtureDef.shape = shape;
        fixtureDef.density = 1.0f;
        fixtureDef.friction = 0.0f;
        fixtureDef.restitution = 0.0f;

        fixtureDef.filter.categoryBits = Constants.BIT_PLAYER;
        fixtureDef.filter.maskBits = (short)(Constants.BIT_GROUND | Constants.BIT_ROCK | Constants.BIT_COIN);

        body.createFixture(fixtureDef).setUserData("PLAYER");
        shape.dispose();
    }

    private Texture createProceduralTexture() {
        Pixmap pixmap = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.CLEAR);
        pixmap.fill();
        pixmap.setColor(Color.WHITE);
        pixmap.fillCircle(32, 32, 30);
        pixmap.setColor(new Color(0.9f, 0.4f, 0.4f, 1f));
        pixmap.fillRectangle(10, 25, 44, 10);
        Texture tex = new Texture(pixmap);
        pixmap.dispose();
        return tex;
    }

    public void update(float delta, boolean physicsContact) {
        if (!isActive) return;


        hasGroundNormal = false;
        Vector2 pos = body.getPosition();
        world.rayCast(rayCastCallback, pos, pos.cpy().add(0, -1.6f));

        if (disableMagnetTimer > 0) disableMagnetTimer -= delta;
        if (boostTimer > 0) boostTimer -= delta;

        float currentAngle = body.getAngle() * MathUtils.radDeg;
        boolean raycastHit = hasGroundNormal;


        if ((physicsContact || raycastHit) && disableMagnetTimer <= 0) {

            if (!isGrounded) {
                checkLandingBoost();
                totalRotationInAir = 0;
            }
            isGrounded = true;

            if (hasGroundNormal) {
                float targetAngleRad = (groundNormal.angleRad() - MathUtils.PI / 2);

                float nextAngle = MathUtils.lerpAngle(body.getAngle(), targetAngleRad, 8f * delta);
                body.setTransform(pos, nextAngle);
                body.setAngularVelocity(0);
            }

        } else {

            isGrounded = false;
            float deltaAngle = currentAngle - prevAngle;
            while (deltaAngle <= -180) deltaAngle += 360;
            while (deltaAngle > 180) deltaAngle -= 360;
            totalRotationInAir += Math.abs(deltaAngle);

            if (Gdx.input.isTouched() || Gdx.input.isKeyPressed(Input.Keys.SPACE)) {
                body.setAngularVelocity(-AIR_SPIN_SPEED * MathUtils.degRad);
            }
        }
        prevAngle = currentAngle;


        applyMovementPhysics(delta);


        handleJumpInput();

        updateTrail();
    }

    private void applyMovementPhysics(float delta) {
        float desiredSpeed = BASE_SPEED;

        if (boostTimer > 0) {
            desiredSpeed = BOOST_SPEED;
        }



        if (isGrounded && hasGroundNormal && groundNormal.x > 0.05f) {



            desiredSpeed += SLOPE_BONUS_SPEED * groundNormal.x;
        }

        Vector2 vel = body.getLinearVelocity();
        float currentSpeed = vel.len();




        float lerpFactor = 0.6f;


        if (!isGrounded) lerpFactor = 0.2f;

        float newSpeed = MathUtils.lerp(currentSpeed, desiredSpeed, lerpFactor * delta);

        if (isGrounded && hasGroundNormal) {
            Vector2 tangent = new Vector2(groundNormal.y, -groundNormal.x);
            if (tangent.x < 0) tangent.scl(-1);

            vel.set(tangent).scl(newSpeed);


            body.applyForceToCenter(0, GROUND_STICK_FORCE, true);
        } else {

            if (vel.x < newSpeed) {
                vel.x = MathUtils.lerp(vel.x, newSpeed, 0.5f * delta);
            }
        }

        body.setLinearVelocity(vel);
    }

    private void handleJumpInput() {
        if (isGrounded && (Gdx.input.justTouched() || Gdx.input.isKeyJustPressed(Input.Keys.SPACE))) {
            body.applyLinearImpulse(new Vector2(0, JUMP_FORCE), body.getWorldCenter(), true);
            isGrounded = false;
            disableMagnetTimer = 0.25f;
            body.setAngularVelocity(-1f);
        }
    }

    private void checkLandingBoost() {
        if (totalRotationInAir >= 330f) {
            boostTimer = 3.0f;
        }
    }

    public void stopPlayer() {
        isActive = false;
    }

    private void updateTrail() {
        trailPoints.insert(0, new Vector2(body.getPosition()));
        if (trailPoints.size > MAX_TRAIL_LENGTH) {
            trailPoints.removeIndex(trailPoints.size - 1);
        }
    }

    public void drawTrail(ShapeRenderer sr) {
        if (trailPoints.size < 2) return;
        sr.setColor(1f, 1f, 1f, 0.3f);
        for (int i = 0; i < trailPoints.size - 1; i++) {
            Vector2 p1 = trailPoints.get(i);
            Vector2 p2 = trailPoints.get(i+1);
            float progress = 1f - ((float)i / MAX_TRAIL_LENGTH);
            sr.rectLine(p1.x, p1.y, p2.x, p2.y, progress * 0.4f);
        }
    }

    public void render(SpriteBatch batch) {
        if (body == null) return;
        Vector2 pos = body.getPosition();
        float rotation = body.getAngle() * MathUtils.radDeg;
        float diameter = RADIUS * 2;

        if (!isActive) batch.setColor(0.5f, 0.5f, 0.5f, 1);

        batch.draw(textureRegion,
            pos.x - RADIUS, pos.y - RADIUS,
            RADIUS, RADIUS,
            diameter, diameter,
            1f, 1f,
            rotation);

        batch.setColor(1, 1, 1, 1);
    }

    public Vector2 getPosition() { return body.getPosition(); }
    public Vector2 getVelocity() { return body.getLinearVelocity(); }
    public Body getBody() { return body; }
    public void dispose() { texture.dispose(); }
}
