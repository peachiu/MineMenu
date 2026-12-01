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

// World
#define WAVING_PLANTS
#define WAVING_LEAVES
#define WATER_STYLE 1                 // [0 1 2]
#define FOG_DENSITY 1.00              // [0.50 0.75 1.00 1.25 1.50]

// Camera
//#define MOTION_BLUR
#define MOTION_BLUR_STRENGTH 0.50     // [0.25 0.50 0.75 1.00]
#define MOTION_BLUR_SAMPLES 4         // [3 4 6 8]
#define BLOOM
#define BLOOM_STRENGTH 0.50           // [0.25 0.50 0.75 1.00 1.50]
#define VIGNETTE

// Colours
#define EXPOSURE 1.00                 // [0.80 0.90 1.00 1.10 1.20 1.30]
#define SATURATION 1.15               // [0.80 0.90 1.00 1.10 1.15 1.20 1.30 1.40]
#define CONTRAST 1.05                 // [0.90 1.00 1.05 1.10 1.20]
#define WARMTH 0.05                   // [-0.10 -0.05 0.00 0.05 0.10 0.15]

#ifdef SHADOWS
#endif
#ifdef MOTION_BLUR
#endif
#ifdef BLOOM
#endif
#ifdef VIGNETTE
#endif
#ifdef WAVING_PLANTS
#endif
#ifdef WAVING_LEAVES
#endif
