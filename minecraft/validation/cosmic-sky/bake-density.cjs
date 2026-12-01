const {png, smooth, detail, write} = require('./bake.cjs');

const normalize = v => {
    const m = Math.hypot(...v);
    return v.map(x => x/m);
};
const dot = (a,b) => a[0]*b[0] + a[1]*b[1] + a[2]*b[2];
const cross = (a,b) => [a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0]];
function field(direction, radius, lean, winding) {
    const axis = normalize(direction);
    const tangent = normalize(cross([0,1,0], axis));
    const vertical = cross(axis, tangent);
    const cos = Math.cos(lean), sin = Math.sin(lean);
    return function(ray, fog, grain) {
        if (dot(ray,axis) < 1 - radius*radius*2) return [0,0];
        const x = dot(ray,tangent)/radius, y = dot(ray,vertical)/radius;
        const u = x*cos + y*sin;
        const v = (-x*sin+y*cos)*1.54;
        const r = Math.hypot(u,v);
        const angle = Math.atan2(v,u);
        const stream = 0.5 + 0.5*Math.cos(2*angle + winding*Math.log(r+0.19) + 2.4*(fog-0.5));
        const envelope = (1-smooth(0.35,1.27,r));
        const arms = smooth(0.43,0.93,stream)*envelope*smooth(0.045,0.39,r);
        const dust = envelope*(0.21+0.79*smooth(0.29,0.67,fog));
        const core = Math.exp(-12*r*r)*(0.49+0.51*grain);
        return [0.70*arms*(0.46+0.54*grain)+0.37*dust,core];
    };
}

const western = field([-0.84,0.49,0.22],0.26,-0.54,3.1);
const northern = field([-0.30,0.60,-0.74],0.25,0.57,-3.7);
const far = field([0.66,0.60,0.45],0.26,0.24,3.4);
const size = 512;
const atlas = 'shaderpacks/Tower of Entropy - Fantasy Foundation/shaders/textures/fantasy/cosmos-density.png';
write(atlas,png(size,size,(u,v) => {
    const a = 2*(u+0.5)/size-1, b = 2*(v+0.5)/size-1;
    const ray = normalize([a,Math.max(0,1-Math.abs(a)-Math.abs(b)),b]);
    const [x,y,z] = ray;
    const fog = detail(x*8.3+3,y*8.3-9,z*8.3+2);
    const grain = detail(x*23+13,y*23-4,z*23-7);
    const [left,nucleusA] = western(ray,fog,grain);
    const [right,nucleusB] = northern(ray,1-fog,grain);
    const [back,nucleusC] = far(ray,fog,grain);
    const arc = Math.abs(-0.63*x+0.30*y-0.72*z + 0.41*(fog-0.5));
    const ribbon = (1-smooth(0.015,0.225,arc))*smooth(0.31,0.69,fog)*(0.38+0.62*grain);
    const mist = smooth(0.39,0.69,detail(x*4.5-19,y*4.5+5,z*4.5))*smooth(0.31,0.71,fog);
    return [
        255*(left + 0.5*back),
        255*(right + 0.45*back + 0.61*ribbon),
        255*(0.68*mist + 0.32*ribbon),
        255*(0.34*nucleusA + 0.28*nucleusB + 0.24*nucleusC + 0.20*ribbon)
    ];
}));
write(atlas+'.mcmeta',JSON.stringify({texture:{blur:true,clamp:true}})+'\n');
