#ifndef TOE_DUNGEON_ATMOSPHERE
#define TOE_DUNGEON_ATMOSPHERE

uniform int toeDungeonAtmosphere;

struct DungeonAtmosphere {
    vec3 horizon;
    vec3 zenith;
    vec3 fog;
    float density;
    float burden;
    float exposure;
    float saturation;
    float contrast;
};

DungeonAtmosphere dungeonAtmosphere() {
    // IDs match DimensionAtmospheres.THEMES in the client.
    int id = toeDungeonAtmosphere;
    if (id == 1) return DungeonAtmosphere(vec3(.48,.25,.17),vec3(.17,.14,.16),vec3(.51,.29,.21),.0080,.88,.96,1.03,1.05);
    if (id == 2) return DungeonAtmosphere(vec3(.44,.53,.35),vec3(.19,.29,.23),vec3(.46,.52,.36),.0120,.80,.99,.94,1.02);
    if (id == 3) return DungeonAtmosphere(vec3(.58,.39,.52),vec3(.29,.19,.38),vec3(.45,.34,.54),.0075,.44,1.01,1.07,1.02);
    if (id == 4) return DungeonAtmosphere(vec3(.53,.67,.86),vec3(.28,.35,.63),vec3(.49,.57,.76),.0052,.21,1.03,1.05,1.01);
    if (id == 5) return DungeonAtmosphere(vec3(.42,.40,.30),vec3(.20,.21,.20),vec3(.41,.41,.31),.0100,.95,.99,.87,1.04);
    if (id == 6) return DungeonAtmosphere(vec3(.88,.72,.46),vec3(.39,.54,.60),vec3(.76,.63,.44),.0064,.13,1.02,.96,1.02);
    if (id == 7) return DungeonAtmosphere(vec3(.62,.71,.49),vec3(.27,.45,.38),vec3(.56,.65,.47),.0058,.35,1.02,1.06,1.00);
    if (id == 8) return DungeonAtmosphere(vec3(.74,.85,.93),vec3(.38,.56,.76),vec3(.65,.76,.88),.0090,.73,1.02,.91,1.02);
    if (id == 9) return DungeonAtmosphere(vec3(.19,.27,.39),vec3(.08,.12,.21),vec3(.19,.25,.34),.0094,.79,.98,.94,1.02);
    if (id == 10) return DungeonAtmosphere(vec3(.72,.38,.37),vec3(.32,.19,.27),vec3(.61,.35,.37),.0078,.56,1.00,1.05,1.03);
    if (id == 11) return DungeonAtmosphere(vec3(.56,.69,.47),vec3(.22,.42,.38),vec3(.48,.64,.51),.0094,.57,1.01,1.05,1.00);
    if (id == 12) return DungeonAtmosphere(vec3(.56,.74,.76),vec3(.24,.52,.68),vec3(.44,.65,.71),.0075,.59,1.01,.98,1.01);
    if (id == 13) return DungeonAtmosphere(vec3(.80,.52,.37),vec3(.40,.43,.58),vec3(.67,.48,.34),.0063,.24,1.02,1.06,1.03);
    if (id == 14) return DungeonAtmosphere(vec3(.32,.52,.53),vec3(.12,.25,.34),vec3(.20,.42,.45),.0100,.74,.98,.96,1.05);
    return DungeonAtmosphere(vec3(.72,.76,.83),vec3(.33,.46,.68),vec3(.57,.66,.79),.0049,.37,1.03,.96,1.03);
}

#endif
