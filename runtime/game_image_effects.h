#pragma once
// In-game image effects: strict settings contract and CPU reference implementation.
// The reference is deliberately independent of Vulkan so its math can be tested on the host.
// The renderer may use it as a correctness oracle; it is not, by itself, a production GPU pass.
#include <algorithm>
#include <cmath>
#include <cstddef>
#include <cstdint>
#include <cstring>
#include <vector>

namespace recomp::gpu::image_effects {

constexpr int SaturationMin=0, SaturationMax=200, SaturationDefault=100;
constexpr int ExposureMin=-40, ExposureMax=40, ExposureDefault=0; // tenths of a stop
constexpr int ContrastMin=0, ContrastMax=200, ContrastDefault=100;
constexpr int BlurMin=0, BlurMax=4, BlurDefault=0;
constexpr std::size_t TextCap=128;
constexpr const char* CapabilityMarker="recomp-cap:game-image-effects1";

struct Settings {
    int saturation=SaturationDefault;
    int exposure=ExposureDefault;
    int contrast=ContrastDefault;
    int blur=BlurDefault;
    constexpr bool active() const noexcept {
        return saturation!=SaturationDefault || exposure!=ExposureDefault ||
               contrast!=ContrastDefault || blur!=BlurDefault;
    }
};

inline bool parseInteger(const char* s,std::size_t n,int& out) noexcept {
    if(!s || !n || n>8)return false;
    bool negative=false;std::size_t i=0;
    if(s[0]=='-'){negative=true;i=1;if(i==n)return false;}
    int value=0;
    for(;i<n;++i){if(s[i]<'0'||s[i]>'9')return false;value=value*10+(s[i]-'0');}
    out=negative?-value:value;return true;
}

// Format: saturation=100\nexposure=0\ncontrast=100\nblur=0\n.
// Unknown keys, duplicates, malformed numbers, oversized files and out-of-range values
// reject the whole file; callers retain neutral defaults rather than applying partial state.
inline bool parse(const char* data,std::size_t size,Settings& out) noexcept {
    if(!data || !size || size>=TextCap)return false;
    Settings next{};unsigned seen=0;std::size_t at=0;
    while(at<size) {
        std::size_t end=at;while(end<size && data[end]!='\n')++end;
        std::size_t first=at,last=end;
        while(first<last && (data[first]==' '||data[first]=='\t'||data[first]=='\r'))++first;
        while(last>first && (data[last-1]==' '||data[last-1]=='\t'||data[last-1]=='\r'))--last;
        if(first<last) {
            std::size_t eq=first;while(eq<last && data[eq]!='=')++eq;
            if(eq==last)return false;
            const std::size_t keyN=eq-first,valN=last-eq-1;int value=0;
            if(!parseInteger(data+eq+1,valN,value))return false;
            unsigned bit=0;
            if(keyN==10 && std::memcmp(data+first,"saturation",10)==0) {
                bit=1;if(value<SaturationMin||value>SaturationMax)return false;next.saturation=value;
            } else if(keyN==8 && std::memcmp(data+first,"exposure",8)==0) {
                bit=2;if(value<ExposureMin||value>ExposureMax)return false;next.exposure=value;
            } else if(keyN==8 && std::memcmp(data+first,"contrast",8)==0) {
                bit=4;if(value<ContrastMin||value>ContrastMax)return false;next.contrast=value;
            } else if(keyN==4 && std::memcmp(data+first,"blur",4)==0) {
                bit=8;if(value<BlurMin||value>BlurMax)return false;next.blur=value;
            } else return false;
            if(seen&bit)return false;
            seen|=bit;
        }
        at=end+1;
    }
    if(seen!=15)return false;
    out=next;return true;
}

inline std::uint8_t channel(float x) noexcept {
    return static_cast<std::uint8_t>(std::clamp(std::lround(x),0l,255l));
}

// RGBA8 reference. Alpha is preserved. A zero-blur neutral configuration is byte-exact.
inline void applyColour(std::uint8_t* rgba,std::size_t pixels,const Settings& s) noexcept {
    if(!rgba || pixels==0 || (s.saturation==SaturationDefault && s.exposure==ExposureDefault && s.contrast==ContrastDefault))return;
    const float sat=float(s.saturation)/100.0f;
    const float con=float(s.contrast)/100.0f;
    const float exposure=std::exp2(float(s.exposure)/10.0f);
    for(std::size_t i=0;i<pixels;++i) {
        auto* p=rgba+i*4;
        const float r=float(p[0]),g=float(p[1]),b=float(p[2]);
        const float luma=0.2126f*r+0.7152f*g+0.0722f*b;
        const float rr=((luma+(r-luma)*sat)*exposure-127.5f)*con+127.5f;
        const float gg=((luma+(g-luma)*sat)*exposure-127.5f)*con+127.5f;
        const float bb=((luma+(b-luma)*sat)*exposure-127.5f)*con+127.5f;
        p[0]=channel(rr);p[1]=channel(gg);p[2]=channel(bb);
    }
}

// Separable box blur reference. Radius 1..4; alpha is not blurred. The renderer must
// allocate/reuse scratch storage outside the frame loop before using this on live frames.
inline void applyBlur(std::uint8_t* rgba,unsigned width,unsigned height,int radius,
                      std::vector<std::uint8_t>& scratch) {
    if(!rgba || !width || !height || radius<=0)return;
    radius=std::clamp(radius,BlurMin,BlurMax);
    const std::size_t bytes=std::size_t(width)*height*4;
    if(bytes/4!=std::size_t(width)*height)return;
    scratch.resize(bytes);
    // Horizontal sliding window: O(width*height), independent of blur radius.
    for(unsigned y=0;y<height;++y) {
        unsigned sum[3]={0,0,0};
        unsigned count=std::min(width-1,unsigned(radius))+1;
        for(unsigned xx=0;xx<count;++xx) {
            const auto* p=rgba+(std::size_t(y)*width+xx)*4;
            for(unsigned c=0;c<3;++c)sum[c]+=p[c];
        }
        for(unsigned x=0;x<width;++x) {
            auto* q=scratch.data()+(std::size_t(y)*width+x)*4;
            for(unsigned c=0;c<3;++c)q[c]=static_cast<std::uint8_t>((sum[c]+count/2)/count);
            q[3]=rgba[(std::size_t(y)*width+x)*4+3];
            if(x>=unsigned(radius)) {
                const auto* p=rgba+(std::size_t(y)*width+x-unsigned(radius))*4;
                for(unsigned c=0;c<3;++c)sum[c]-=p[c];
                --count;
            }
            const unsigned add=x+unsigned(radius)+1;
            if(add<width) {
                const auto* p=rgba+(std::size_t(y)*width+add)*4;
                for(unsigned c=0;c<3;++c)sum[c]+=p[c];
                ++count;
            }
        }
    }
    // Vertical sliding window over the horizontal result.
    for(unsigned x=0;x<width;++x) {
        unsigned sum[3]={0,0,0};
        unsigned count=std::min(height-1,unsigned(radius))+1;
        for(unsigned yy=0;yy<count;++yy) {
            const auto* p=scratch.data()+(std::size_t(yy)*width+x)*4;
            for(unsigned c=0;c<3;++c)sum[c]+=p[c];
        }
        for(unsigned y=0;y<height;++y) {
            auto* q=rgba+(std::size_t(y)*width+x)*4;
            for(unsigned c=0;c<3;++c)q[c]=static_cast<std::uint8_t>((sum[c]+count/2)/count);
            if(y>=unsigned(radius)) {
                const auto* p=scratch.data()+(std::size_t(y-unsigned(radius))*width+x)*4;
                for(unsigned c=0;c<3;++c)sum[c]-=p[c];
                --count;
            }
            const unsigned add=y+unsigned(radius)+1;
            if(add<height) {
                const auto* p=scratch.data()+(std::size_t(add)*width+x)*4;
                for(unsigned c=0;c<3;++c)sum[c]+=p[c];
                ++count;
            }
        }
    }
}

} // namespace recomp::gpu::image_effects
