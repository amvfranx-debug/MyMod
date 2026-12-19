extend("fiskheroes:hero_basic");
loadTextures({
    "layer1": "gwen:gwen_stacy_layer1",
    "layer2": "gwen:gwen_stacy_layer2",
    "web_small": "gwen:web/gwen_web",
    "web_large": "gwen:web/gwen_web_24",
    "web_rope": "gwen:web/gwen_web_rope",
    "web_rope_base": "gwen:web/gwen_web",
    "slim": "gwen:gwen_stacy_layer1"
});

var utils = implement("fiskheroes:external/utils");
var slimRightArmEffect;
var slimLeftArmEffect;
var slimRightLegEffect;
var slimLeftLegEffect;

function init(renderer) {
    parent.init(renderer);
    renderer.showModel("CHESTPLATE", "body");
    renderer.showModel("LEGGINGS", "body");
    renderer.showModel("BOOTS", []);
}

function initEffects(renderer) {
    var webs = renderer.bindProperty("fiskheroes:webs");
    webs.textureSmall.set("web_small");
    webs.textureLarge.set("web_large");
    webs.textureRope.set("web_rope");
    webs.textureRopeBase.set("web_rope_base");

    slimRightArmEffect = renderer.createEffect("fiskheroes:model").setModel(
        utils.createModel(renderer, "gwen:gwen_slim_right_arm", "slim")
    );
    slimRightArmEffect.anchor.set("rightArm");

    slimLeftArmEffect = renderer.createEffect("fiskheroes:model").setModel(
        utils.createModel(renderer, "gwen:gwen_slim_left_arm", "slim")
    );
    slimLeftArmEffect.anchor.set("leftArm");

    slimRightLegEffect = renderer.createEffect("fiskheroes:model").setModel(
        utils.createModel(renderer, "gwen:gwen_slim_right_leg", "slim")
    );
    slimRightLegEffect.anchor.set("rightLeg");

    slimLeftLegEffect = renderer.createEffect("fiskheroes:model").setModel(
        utils.createModel(renderer, "gwen:gwen_slim_left_leg", "slim")
    );
    slimLeftLegEffect.anchor.set("leftLeg");
}

function initAnimations(renderer) {
    parent.initAnimations(renderer);
    renderer.removeCustomAnimation("basic.AIMING");

    addAnimationWithData(renderer, "gwen.AIMING", "fiskheroes:web_aim_right", "fiskheroes:web_aim_right_timer").priority = 2;
    addAnimationWithData(renderer, "gwen.AIMING_LEFT", "fiskheroes:web_aim_left", "fiskheroes:web_aim_left_timer").priority = 2;
    addAnimationWithData(renderer, "gwen.WEB_RAPPEL", "fiskheroes:web_rappel", "fiskheroes:web_rappel_timer").priority = 5;

    utils.addAnimationEvent(renderer, "WEBSWING_DEFAULT", "fiskheroes:swing_default");
    utils.addAnimationEvent(renderer, "WEBSWING_RIGHT", "fiskheroes:swing_right");
    utils.addAnimationEvent(renderer, "WEBSWING_LEFT", "fiskheroes:swing_left");
    utils.addAnimationEvent(renderer, "WEBSWING_TRICK_DEFAULT", [
        "fiskheroes:swing_roll",
        "fiskheroes:swing_roll2",
        "fiskheroes:swing_roll5"
    ]);
    utils.addAnimationEvent(renderer, "WEBSWING_TRICK_RIGHT", "fiskheroes:swing_rotate_right");
    utils.addAnimationEvent(renderer, "WEBSWING_TRICK_LEFT", "fiskheroes:swing_rotate_left");
    utils.addAnimationEvent(renderer, "WEBSWING_ZIP", "fiskheroes:swing_zip");
    utils.addAnimationEvent(renderer, "WEBSWING_DIVE", [
        "fiskheroes:swing_dive",
        "fiskheroes:swing_dive2"
    ]);
    utils.addAnimationEvent(renderer, "WEBSWING_LEAP", "fiskheroes:swing_springboard");
    utils.addAnimationEvent(renderer, "WEBSWING_SHOOT_RIGHT", "fiskheroes:web_swing_shoot_right");
    utils.addAnimationEvent(renderer, "WEBSWING_SHOOT_LEFT", "fiskheroes:web_swing_shoot_left");
    utils.addAnimationEvent(renderer, "WEBSHOOTER_SHOOT_RIGHT", "fiskheroes:web_shoot_right");
    utils.addAnimationEvent(renderer, "WEBSHOOTER_SHOOT_LEFT", "fiskheroes:web_shoot_left");
    utils.addAnimationEvent(renderer, "CEILING_CRAWL", "fiskheroes:crawl_ceiling");
}

function render(entity, renderLayer, isFirstPersonArm) {
    if (renderLayer == "CHESTPLATE") {
        slimRightArmEffect.render();
        slimLeftArmEffect.render();
    }

    if (!isFirstPersonArm && (renderLayer == "BOOTS" || renderLayer == "LEGGINGS" && entity.getWornBoots().isEmpty())) {
        slimRightLegEffect.render();
        slimLeftLegEffect.render();
    }
}
