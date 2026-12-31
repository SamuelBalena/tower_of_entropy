#define SHADOW_RESOLUTION 1024 // [512 1024 2048]
#define SHADOW_FILTER 1 // [0 1 2]
#define LAVA_DETAIL 1 // [0 1 2]
#define ANTIALIASING 2 // [0 1 2]
#define AA_QUALITY 2 // [1 2 3]
#define AA_STRENGTH 0.85 // [0.60 0.75 0.85 1.00]
#define MATERIAL_QUALITY 2 // [0 1 2 3]
#define MATERIAL_SPECULAR 0.80 // [0.00 0.40 0.60 0.80 1.00]
#define MATERIAL_NORMAL 0.75 // [0.00 0.35 0.55 0.75 1.00]
#define MATERIAL_LABPBR 1 // [0 1]
#define WATER_DETAIL 1 // [0 1 2]
#define WATER_SSR 1 // [0 1]
#define EXPOSURE 1.00 // [0.85 0.95 1.00 1.05 1.15]
#define SATURATION 1.12 // [1.00 1.06 1.12 1.18 1.24]
#define CONTRAST 1.05 // [0.95 1.00 1.05 1.10 1.15]
#define MAGIC 0.60 // [0.00 0.30 0.60 1.00]
const int shadowMapResolution = SHADOW_RESOLUTION;
#if SHADOW_RESOLUTION == 512
const float shadowDistance = 44.0;
#elif SHADOW_RESOLUTION == 2048
const float shadowDistance = 100.0;
#else
const float shadowDistance = 68.0;
#endif
const float shadowDistanceRenderMul = 1.0;
const bool shadowtex0Nearest = true;

// Regional sky
#define AURORA 1 // [0 1]
#define AURORA_FREQUENCY 0.65 // [0.25 0.40 0.50 0.65 0.80 1.00]
#define AURORA_INTENSITY 0.85 // [0.45 0.60 0.75 0.85 1.00 1.20]
#define AURORA_SPEED 1.0 // [0.5 0.75 1.0 1.25 1.5]
#define AURORA_QUALITY 2 // [1 2 3]
#define AURORA_COLOR 1.0 // [0.65 0.80 1.0 1.15]
#define STAR_SIZE 0.70 // [0.65 0.70 0.75 0.85 1.00]
#define STAR_TWINKLE 1 // [0 1]
#define STAR_TWINKLE_STRENGTH 1.0 // [0.50 0.75 1.0 1.25]
#define RAIN_OPACITY 0.38 // [0.22 0.30 0.38 0.48 0.60]
#define RAIN_SIZE 1.0 // [0.75 0.90 1.0 1.10 1.20]
#define RAIN_WIND 1.0 // [0.0 0.50 1.0 1.25]
#define PRECIPITATION_QUALITY 2 // [1 2 3]

// Atmospheric extinction
#define FOG_MODE 4 // [0 1 2 3 4]
#define FOG_QUALITY 2 // [1 2 3]
#define FOG_INTENSITY 1.0 // [0.50 0.65 0.80 1.0 1.20 1.40]
#define SUN_RAYS 2 // [0 1 2 3]
#define WET_SURFACES 2 // [0 1 2 3]
#define WINTER_WEATHER 2 // [0 1 2 3]
#define ADVANCED_SHADOWS 2 // [0 1 2 3]
#define DYNAMIC_LIGHT 2 // [0 1 2 3]
#define DIMENSION_FOG 2 // [0 1 2 3]
#define VEGETATION_WIND 2 // [0 1 2 3]
#define SCREEN_AO 2 // [0 1 2 3]
#define CONTACT_SHADOWS 2 // [0 1 2 3]
#define SOLID_REFLECTIONS 2 // [0 1 2 3]
#define SELECTIVE_BLOOM 1 // [0 1 2 3]
#define EQUIPMENT_PBR 1 // [0 1]
#define PUDDLE_REFLECTIONS 1 // [0 1]
const float wetnessHalflife = 4.0;
const float drynessHalflife = 14.0;

#define COSMIC_SKY 1 // [0 1]
#define COSMIC_NEBULA 0.65 // [0.0 0.35 0.65 1.0]
#define COSMIC_BAND 0.65 // [0.0 0.35 0.65 1.0]
#define FANTASY_CHROMA 0.65 // [0.0 0.35 0.65 1.0]

// Soft cube bevel, wrap diffuse & soft corner AO
#define TOE_SOFT_BEVEL 1
#define TOE_BEVEL_HORIZONTAL 0
#define TOE_BEVEL_WIDTH 0.08
#define TOE_BEVEL_STRENGTH 0.26
#define TOE_WRAP_DIFFUSE 1
#define TOE_DIFFUSE_WRAP 0.24
#define TOE_SOFT_AO 1
#define TOE_SOFT_EDGE_SHADE 0
#define TOE_SOFT_MICRO_BLUR 0

// Cinematic visual upgrade (modular toggles)
#define TOE_CINEMATIC_WATER 1
#define TOE_GOD_RAYS 1
#define TOE_GOD_RAY_STRENGTH 0.42
#define TOE_SOFT_BLOOM 1
#define TOE_BLOOM_STRENGTH 0.30
#define TOE_AERIAL_HAZE 1
#define TOE_FOLIAGE_SSS 1
#define TOE_FILMIC_GRADE 1
#define TOE_CINEMATIC_DOF 0

// Temporal stability (TAA by reprojection, zero vertex jitter) & diagnostics
#define TOE_TAA 1
#define TOE_TAA_BLEND 0.84
#define TOE_TAA_SHARPEN 0.18
#define TOE_DIAG_REFLECTIONS 1
#define TOE_DIAG_PROOF_BADGE 0
