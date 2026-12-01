// mine-shader: every option in the Iris menu. Defaults = the "Balanced" profile.

// Lighting
#define SHADOWS                       // Sun and moon shadows
#define SHADOW_FILTER 1               // [0 1 2]
#define SHADOW_STRENGTH 0.70          // [0.40 0.50 0.60 0.70 0.80 0.90 1.00]
const int shadowMapResolution = 1024; // [512 1024 1536 2048 3072]
const float shadowDistance = 64.0;    // [32.0 48.0 64.0 96.0 128.0 160.0]
const float sunPathRotation = -25.0;  // [-40.0 -30.0 -25.0 -15.0 0.0 15.0 25.0 40.0]
const float shadowDistanceRenderMul = 1.0;
#define SUN_WARMTH 0.35               // [0.00 0.15 0.25 0.35 0.50 0.70]
#define TORCH_FLICKER                 // Torches and fire flicker a little
#define BLOCKLIGHT_WARMTH 0.50        // [0.00 0.25 0.50 0.75 1.00]
#define GLOWING_ORES                  // Ores, lava, torches and lamps glow
#define GLOW_STRENGTH 1.00            // [0.50 0.75 1.00 1.50 2.00]

// Sky
#define CLOUD_STYLE 1                 // [0 1 2]
#define CLOUD_AMOUNT 0.50             // [0.30 0.40 0.50 0.60 0.70]
#define CLOUD_SPEED 1.00              // [0.00 0.50 1.00 2.00 3.00]
#define STAR_TWINKLE                  // Stars twinkle
#define AURORA                        // Northern lights at night
#define AURORA_BRIGHTNESS 1.00        // [0.50 0.75 1.00 1.50 2.00]
#define SHOOTING_STARS                // Shooting stars at night
//#define GOD_RAYS                    // Sun rays (light shafts)
#define GOD_RAYS_STRENGTH 0.50        // [0.25 0.50 0.75 1.00]
#define GOD_RAYS_SAMPLES 12           // [8 12 16 24 32]
//#define LENS_FLARE                  // Lens flare when you look at the sun

// Water
#define WATER_STYLE 1                 // [0 1 2]
//#define WATER_REFLECTIONS           // Real reflections of the world and the sun
#define SSR_STEPS 12                  // [8 12 16 24 32]
#define WAVE_HEIGHT 1.00              // [0.00 0.50 1.00 1.50 2.00]
#define WAVE_SPEED 1.00               // [0.50 1.00 1.50 2.00]
#define UNDERWATER_WAVES              // The picture wobbles under water
#define CAUSTICS                      // Moving light patterns under water

// World
#define WAVING_PLANTS
#define WAVING_LEAVES
#define WAVING_EXTRAS                 // Lava surface and lily pads move
#define WIND_STRENGTH 1.00            // [0.50 0.75 1.00 1.50 2.00]
//#define RAIN_PUDDLES                // Wet ground and puddles in the rain
#define FOG_DENSITY 1.00              // [0.50 0.75 1.00 1.25 1.50]

// Camera
//#define MOTION_BLUR
#define MOTION_BLUR_STRENGTH 0.50     // [0.25 0.50 0.75 1.00]
#define MOTION_BLUR_SAMPLES 4         // [3 4 6 8 12]
#define BLOOM
#define BLOOM_STRENGTH 0.50           // [0.25 0.50 0.75 1.00 1.50]
#define VIGNETTE
//#define DEPTH_OF_FIELD              // Blurs what you aren't looking at
#define DOF_STRENGTH 1.00             // [0.50 1.00 1.50 2.00]
//#define CHROMATIC_ABERRATION        // Colour fringes at the edges of the screen
//#define SHARPEN                     // Crisper textures

// Colours
#define EXPOSURE 1.00                 // [0.80 0.90 1.00 1.10 1.20 1.30]
#define SATURATION 1.15               // [0.80 0.90 1.00 1.10 1.15 1.20 1.30 1.40]
#define CONTRAST 1.05                 // [0.90 1.00 1.05 1.10 1.20]
#define WARMTH 0.05                   // [-0.10 -0.05 0.00 0.05 0.10 0.15]

// (Iris only lists an on/off option when it's used in an #ifdef.)
#ifdef SHADOWS
#endif
#ifdef TORCH_FLICKER
#endif
#ifdef GLOWING_ORES
#endif
#ifdef STAR_TWINKLE
#endif
#ifdef AURORA
#endif
#ifdef SHOOTING_STARS
#endif
#ifdef GOD_RAYS
#endif
#ifdef LENS_FLARE
#endif
#ifdef WATER_REFLECTIONS
#endif
#ifdef UNDERWATER_WAVES
#endif
#ifdef CAUSTICS
#endif
#ifdef WAVING_PLANTS
#endif
#ifdef WAVING_LEAVES
#endif
#ifdef WAVING_EXTRAS
#endif
#ifdef RAIN_PUDDLES
#endif
#ifdef MOTION_BLUR
#endif
#ifdef BLOOM
#endif
#ifdef VIGNETTE
#endif
#ifdef DEPTH_OF_FIELD
#endif
#ifdef CHROMATIC_ABERRATION
#endif
#ifdef SHARPEN
#endif

// Ground gets wet within ~15 s of rain and dries in ~10 s (Iris's defaults are slower).
const float wetnessHalflife = 300.0;
const float drynessHalflife = 200.0;
