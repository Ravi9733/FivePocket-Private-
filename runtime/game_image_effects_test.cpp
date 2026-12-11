#include "game_image_effects.h"
#include <cassert>
#include <cstdint>
#include <vector>

using namespace recomp::gpu::image_effects;

int main() {
    Settings settings{};
    const char valid[]="saturation=150\nexposure=-5\ncontrast=110\nblur=2\n";
    assert(parse(valid,sizeof(valid)-1,settings));
    assert(settings.saturation==150 && settings.exposure==-5 && settings.contrast==110 && settings.blur==2);
    assert(settings.active());

    Settings unchanged{};
    const char duplicate[]="saturation=100\nsaturation=100\nexposure=0\ncontrast=100\nblur=0\n";
    assert(!parse(duplicate,sizeof(duplicate)-1,unchanged));
    const char outOfRange[]="saturation=201\nexposure=0\ncontrast=100\nblur=0\n";
    assert(!parse(outOfRange,sizeof(outOfRange)-1,unchanged));
    const char partial[]="saturation=120\nexposure=0\ncontrast=100\n";
    assert(!parse(partial,sizeof(partial)-1,unchanged));
    const char unknown[]="saturation=100\nexposure=0\ncontrast=100\nblur=0\nextra=1\n";
    assert(!parse(unknown,sizeof(unknown)-1,unchanged));
    assert(unchanged.saturation==SaturationDefault && unchanged.exposure==ExposureDefault &&
           unchanged.contrast==ContrastDefault && unchanged.blur==BlurDefault);

    std::uint8_t pixel[]={20,80,160,77};
    const auto original=std::vector<std::uint8_t>(pixel,pixel+4);
    applyColour(pixel,1,Settings{});
    assert(std::equal(pixel,pixel+4,original.begin()));

    Settings vivid{};vivid.saturation=200;
    std::uint8_t grey[]={100,100,100,33};
    applyColour(grey,1,vivid);
    assert(grey[0]==100 && grey[1]==100 && grey[2]==100 && grey[3]==33);

    Settings monochrome{};monochrome.saturation=0;
    std::uint8_t red[]={255,0,0,91};
    applyColour(red,1,monochrome);
    assert(red[0]==red[1] && red[1]==red[2] && red[3]==91);

    Settings brighter{};brighter.exposure=10;
    std::uint8_t mid[]={80,100,120,44};
    applyColour(mid,1,brighter);
    assert(mid[0]>80 && mid[1]>100 && mid[2]>120 && mid[3]==44);

    Settings punchy{};punchy.contrast=150;
    std::uint8_t contrastPixel[]={80,100,120,19};
    applyColour(contrastPixel,1,punchy);
    assert(contrastPixel[0]<80 && contrastPixel[1]==100 && contrastPixel[2]>120 && contrastPixel[3]==19);

    std::uint8_t row[]={0,0,0,255, 255,255,255,128, 0,0,0,64};
    std::vector<std::uint8_t> scratch;
    applyBlur(row,3,1,1,scratch);
    assert(row[0]>0 && row[4]<255 && row[8]>0);
    assert(row[3]==255 && row[7]==128 && row[11]==64);

    std::uint8_t single[]={12,34,56,78};
    applyBlur(single,1,1,BlurMax,scratch);
    assert(single[0]==12 && single[1]==34 && single[2]==56 && single[3]==78);
    return 0;
}
