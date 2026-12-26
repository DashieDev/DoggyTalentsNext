package doggytalents.common.entity.anim;

import doggytalents.api.anim.DogAnimation;
import doggytalents.common.entity.Dog;
import doggytalents.common.util.Util;
import net.minecraft.util.Mth;

public class DogWalkAnimationState {
    
    private final Dog dog;

    //Walking State 
    private SecondOrderDynamics<Float> speedDynamic = SecondOrderDynamics.single(1.2f, 0.5f, 0, 0);
    private float speed, speed0;
    private float position;

    //Running State
    private float runningValue = 0; 
    public static enum WalkState { WALK, ACCEL, RUN, RITEN, SMORZ }
    private WalkState walkState = WalkState.WALK;
    private static final int ACCEL_TIME = 3; 
    private static final int RIT_RESOLVE_TIME = 3; 
    public static final int RIT_TENSION_MAX_TIMESTAMP = 290;
    // 6 ticks compress = 290 milis 
    public float runAnimStopAt = 0;
    public boolean ritenBypass = false;
    private int runBlendTick;
    private int ritTensionTick = 0;
    public int lastRitTensionTick = 0;

    //Banking State
    private float prevYRot = 0;
    private float bankBlend = 0;
    private SecondOrderDynamics<Float> bankingDynamic = SecondOrderDynamics.single(0.6f, 0.5f, 0, 0);
    private float banking0 = 0, banking = 0;

    public DogWalkAnimationState(Dog dog) {
        this.dog = dog;
    }

    public void setSpeed(float val) {
        this.speed = Mth.clamp(val, 0, 1);
    }

    public void update(float rawDeltaMove) {
        if (!this.dog.level().isClientSide)
            return;
        this.speed0 = this.speed;

        float new_speed = this.speedDynamic.update(1/20f, rawDeltaMove * 4);
        setSpeed(new_speed);
        
        this.position = shouldResetPosition(speed0, this.walkState) ? 
            this.speed : this.position + this.speed;
        
        updateRunningValue(rawDeltaMove);
        updateRunningState(this.runningValue);
        updateBankingValue();
    }

    private boolean shouldResetPosition(float speed0, WalkState walkState0) {
        return speed0 < Mth.EPSILON && walkState0 != WalkState.RUN;
    }

    private void updateRunningState(float runningValue) {
        this.walkState = switch (this.walkState) {
            case WALK -> {
                if (runningValue >= this.runningThreshold()) {
                    this.runBlendTick = 0;
                    yield WalkState.ACCEL;
                }

                yield this.walkState;
            }
            case ACCEL -> {
                ++this.runBlendTick;

                if (this.runBlendTick >= ACCEL_TIME) {
                    this.position = 0;
                    yield WalkState.RUN;
                }
                
                yield this.walkState;
            }
            case RUN -> {
                if (runningValue < this.runningThreshold()) {
                    this.runBlendTick = 0;
                    this.runAnimStopAt = this.position(0);
                    this.position = 0;
                    
                    final int run_anim_length_millis = 
                        (int) Util.tickMayWithPartialToMillis(DogAnimation.GALLOP.getLengthTicks());
                    final int current_anim_timestamp = 
                        (int)(runAnimTimeMillisFrom(this.runAnimStopAt) % run_anim_length_millis);
                    final int sprang_time = current_anim_timestamp - RIT_TENSION_MAX_TIMESTAMP;
                    final int sprang_tick = Mth.ceil(Util.millisToTickMayWithPartial(sprang_time));
                    final boolean just_sprang = sprang_time >= 0 && sprang_time <= 250;
                    if (!just_sprang) {
                        this.ritTensionTick = Mth.abs(sprang_tick);
                    } else {
                        this.ritTensionTick = 0;
                    }

                    this.lastRitTensionTick = ritTensionTick;

                    if (this.ritTensionTick <= 0) {
                        this.ritenBypass = true;
                        yield WalkState.SMORZ;
                    }

                    this.ritenBypass = false;
                    yield WalkState.RITEN;
                }

                yield this.walkState;
            }
            case RITEN -> {
                ++this.runBlendTick;
                if (this.runBlendTick >= this.ritTensionTick) {
                    this.runBlendTick = 0;
                    yield WalkState.SMORZ;
                }
                
                yield this.walkState;
            }
            case SMORZ -> {
                ++this.runBlendTick;
                if (this.runBlendTick >= RIT_RESOLVE_TIME) {
                    yield WalkState.WALK;
                }

                yield this.walkState;
            }
        };
    }

    private void updateRunningValue(float rawDeltaMove) {
        if (rawDeltaMove >= 0.2f) {
            this.runningValue += 0.05; //20 ticks to accel.
        } else {
            this.runningValue -= 0.1; //10 ticks to rit.
        }

        this.runningValue = Mth.clamp(this.runningValue, 0, 1);
    }
    
    public static long runAnimTimeMillisFrom(float rawWalkTime) {
        return Util.tickMayWithPartialToMillis(rawWalkTime * 2.5 / 2);
    }

    private void updateBankingValue() {
        float yrot_velocity = Mth.wrapDegrees(dog.getYRot() - this.prevYRot);
        this.prevYRot = dog.getYRot();

        this.banking0 = this.banking;

        if (this.runningValue > 0.5f) {
            this.bankBlend = Mth.clamp(this.bankBlend + 0.05f, 0, 1);
        } else {
            this.bankBlend = Mth.clamp(this.bankBlend - 0.1f, 0, 1);
        }

        float bank_blend = this.bankBlend;
        
        if (bank_blend <= 0) {
            this.bankingDynamic.reset(0f);
            return;
        }

        final float min_speed = 11f;
        final float max_speed = 30f;
        float raw_bank_value = 
            (Mth.abs(yrot_velocity) - min_speed)/(max_speed - min_speed);
        raw_bank_value = Mth.sign(yrot_velocity) * Mth.clamp(raw_bank_value, 0, 1);

        float bank_value = this.bankingDynamic.update(1/20f, raw_bank_value);
        bank_value = bank_blend * Mth.clamp(bank_value, -1, 1);

        this.banking = bank_value;
    }

    public float speed() {
        return this.speed;
    }

    public float speed(float pticks) {
        return Mth.lerp(pticks, this.speed0, this.speed);
    }

    public float position() {
        return this.position;
    }

    public float position(float pticks) {
        return this.position - this.speed * (1.0F - pticks);
    }

    //public float runningBlend(float pticks) {
        // float run_val = Mth.lerp(pticks, this.runningValue0, this.runningValue);
        // final float threshold = runningThreshold();
        // if (run_val <= threshold)
        //     return 0;
        // float ret = (run_val - threshold)/(1 - threshold);
        // return Mth.clamp(ret, 0, 1);
        
    //}

    public WalkState walkState() {
        return this.walkState;
    }

    public float runBlend(float pticks) {
        final boolean do_blend = 
            this.walkState == WalkState.ACCEL || this.walkState == WalkState.SMORZ;
        if (!do_blend)
            return 0;
        final int duration = this.walkState == WalkState.ACCEL ? ACCEL_TIME : RIT_RESOLVE_TIME;
        if (duration <= 0 || this.runBlendTick >= duration) return 1.0f;
        float ret = Mth.clamp((this.runBlendTick + pticks) / (float) duration, 0.0f, 1.0f);
        return Mth.equal(ret, 1) ? 1 : ret;
    }

    public float ritTensionBlend(float pticks) {
        if (this.walkState != WalkState.RITEN || this.ritTensionTick <= 0)
            return 0;
        float ret = Mth.clamp((this.runBlendTick + pticks) / (float) this.ritTensionTick, 0.0f, 1.0f);
        return Mth.equal(ret, 1) ? 1 : ret;
    }

    private float runningThreshold() {
        return 0.5f;
    }

    public float bankValue(float pticks) {
        if (!isBanking())
            return 0;
        var ret = Mth.lerp(pticks, this.banking0, this.banking);
        return Mth.clamp(ret, -1, 1);
    }

    public boolean isBanking() {
        return !Mth.equal(this.banking, 0);
    }

    public float maxBankZRot() {
        return 45;
    }
    
    public boolean isMoving() {
        return this.speed > Mth.EPSILON;
    }

}