#pragma once
// 3-tier Android big.LITTLE CPU topology detection + ADPF Performance Hint session.
// Ported from SilentHillCollection-Android engine optimizations:
//  - Tier 1: /sys/devices/system/cpu/cpuN/cpu_capacity (Linux EAS)
//  - Tier 2: /sys/devices/system/cpu/cpuN/cpufreq/{cpuinfo,scaling}_max_freq
//  - Tier 3: midr_el1 + /proc/cpuinfo CPU part IDs
//  - Dynamically resolves APerformanceHintManager from libandroid.so (Android 13-16)
//    so main render & parallel frame threads stay on big cores with stable clocks.

#if defined(XR_PLATFORM_ANDROID) || defined(__ANDROID__)
#include <android/log.h>
#include <dlfcn.h>
#include <sched.h>
#include <sys/syscall.h>
#include <unistd.h>

#include <algorithm>
#include <atomic>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <mutex>
#include <vector>

namespace oxr_perf
{
constexpr int kMaxCpus = 32;

struct Topology
{
    bool has_split = false;
    uint32_t big_mask = 0;
    uint32_t little_mask = 0;
    int ncpu = 1;
    int nbig = 0;
    int nlittle = 0;
    const char* method = "uniform";
};

inline int CpuPartTier(uint32_t part)
{
    switch (part)
    {
    case 0xD03u: case 0xD05u: case 0xD46u: case 0xD80u:
    case 0x801u: case 0x803u: case 0x805u:
        return 1; // LITTLE
    case 0xD07u: case 0xD08u: case 0xD09u: case 0xD0Au: case 0xD0Bu:
    case 0xD0Du: case 0xD0Eu: case 0xD41u: case 0xD42u: case 0xD44u:
    case 0xD47u: case 0xD48u: case 0xD4Bu: case 0xD4Du: case 0xD4Eu:
    case 0xD81u: case 0xD82u: case 0xD85u: case 0xD87u:
    case 0x800u: case 0x802u: case 0x804u:
        return 2; // Big / Prime
    default:
        return 0;
    }
}

namespace detail
{
inline long ReadSysfsLong(const char* path)
{
    FILE* f = std::fopen(path, "r");
    if (!f) return 0;
    long v = 0;
    if (std::fscanf(f, "%ld", &v) != 1) v = 0;
    std::fclose(f);
    return v;
}

inline uint32_t ReadSysfsMidrPart(int cpu)
{
    char path[128];
    std::snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/regs/identification/midr_el1", cpu);
    FILE* f = std::fopen(path, "r");
    if (!f) return 0;
    unsigned long long midr = 0;
    if (std::fscanf(f, "%llx", &midr) != 1) midr = 0;
    std::fclose(f);
    return static_cast<uint32_t>((midr >> 4) & 0xFFFull);
}

inline void ParseProcCpuinfo(const char* buf, int ncpu, uint32_t* parts)
{
    if (!buf || !parts || ncpu <= 0) return;
    int cur = -1;
    const char* p = buf;
    while (*p)
    {
        const char* eol = std::strchr(p, '\n');
        size_t len = eol ? size_t(eol - p) : std::strlen(p);
        if (len >= 9 && std::strncmp(p, "processor", 9) == 0)
        {
            const char* c = static_cast<const char*>(std::memchr(p, ':', len));
            if (c)
            {
                int idx = std::atoi(c + 1);
                cur = (idx >= 0 && idx < ncpu) ? idx : -1;
            }
        }
        else if (cur >= 0 && len >= 8 && std::strncmp(p, "CPU part", 8) == 0)
        {
            const char* c = static_cast<const char*>(std::memchr(p, ':', len));
            if (c && parts[cur] == 0u)
            {
                unsigned long v = std::strtoul(c + 1, nullptr, 0);
                if (v > 0ul && v <= 0xFFFul) parts[cur] = uint32_t(v);
            }
        }
        if (!eol) break;
        p = eol + 1;
    }
}

inline bool ApplyMask(uint32_t mask, int ncpu)
{
    if (!mask) return false;
    cpu_set_t set;
    CPU_ZERO(&set);
    if (ncpu > kMaxCpus) ncpu = kMaxCpus;
    for (int i = 0; i < ncpu; ++i)
    {
        if (mask & (1u << i)) CPU_SET(i, &set);
    }
    return sched_setaffinity(0, sizeof(set), &set) == 0;
}
} // namespace detail

inline const Topology& DetectTopology()
{
    static const Topology topo = [] {
        Topology r{};
        int ncpu = int(sysconf(_SC_NPROCESSORS_CONF));
        if (ncpu <= 0) ncpu = 1;
        if (ncpu > kMaxCpus) ncpu = kMaxCpus;
        r.ncpu = ncpu;

        long cap[kMaxCpus]{};
        long khz[kMaxCpus]{};
        uint32_t part[kMaxCpus]{};
        bool missing_part = false;
        long max_cap = 0, min_cap = 0;
        long max_khz = 0, min_khz = 0;

        for (int i = 0; i < ncpu; ++i)
        {
            char path[128];
            std::snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpu_capacity", i);
            cap[i] = detail::ReadSysfsLong(path);
            if (cap[i] > 0)
            {
                if (cap[i] > max_cap) max_cap = cap[i];
                if (min_cap == 0 || cap[i] < min_cap) min_cap = cap[i];
            }
            std::snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpufreq/cpuinfo_max_freq", i);
            khz[i] = detail::ReadSysfsLong(path);
            if (khz[i] <= 0)
            {
                std::snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpufreq/scaling_max_freq", i);
                khz[i] = detail::ReadSysfsLong(path);
            }
            if (khz[i] > 0)
            {
                if (khz[i] > max_khz) max_khz = khz[i];
                if (min_khz == 0 || khz[i] < min_khz) min_khz = khz[i];
            }
            part[i] = detail::ReadSysfsMidrPart(i);
            if (part[i] == 0u) missing_part = true;
        }
        if (missing_part)
        {
            if (FILE* f = std::fopen("/proc/cpuinfo", "r"))
            {
                char buf[16384];
                size_t n = std::fread(buf, 1, sizeof(buf) - 1, f);
                buf[n] = '\0';
                std::fclose(f);
                detail::ParseProcCpuinfo(buf, ncpu, part);
            }
        }

        if (max_cap > 0 && min_cap > 0 && max_cap > min_cap + (max_cap / 10))
        {
            const long thresh = (max_cap + min_cap) / 2;
            for (int i = 0; i < ncpu; ++i)
            {
                if (cap[i] >= thresh) { r.big_mask |= (1u << i); ++r.nbig; }
                else { r.little_mask |= (1u << i); ++r.nlittle; }
            }
            r.has_split = (r.nbig > 0 && r.nlittle > 0);
            r.method = "cpu_capacity";
        }
        else if (max_khz > 0 && min_khz > 0 && max_khz > min_khz + (max_khz / 12))
        {
            const long thresh = (max_khz + min_khz) / 2;
            for (int i = 0; i < ncpu; ++i)
            {
                if (khz[i] >= thresh) { r.big_mask |= (1u << i); ++r.nbig; }
                else { r.little_mask |= (1u << i); ++r.nlittle; }
            }
            r.has_split = (r.nbig > 0 && r.nlittle > 0);
            r.method = "cpufreq";
        }
        else
        {
            for (int i = 0; i < ncpu; ++i)
            {
                int tier = CpuPartTier(part[i]);
                if (tier == 2) { r.big_mask |= (1u << i); ++r.nbig; }
                else if (tier == 1) { r.little_mask |= (1u << i); ++r.nlittle; }
            }
            if (r.nbig > 0 && r.nlittle > 0)
            {
                r.has_split = true;
                r.method = "midr_part";
            }
        }
        return r;
    }();
    return topo;
}

using GetManagerFn = void* (*)();
using CreateSessionFn = void* (*)(void*, const int32_t*, size_t, int64_t);
using ReportActualFn = int (*)(void*, int64_t);
using UpdateTargetFn = int (*)(void*, int64_t);
using CloseSessionFn = void (*)(void*);

struct AdpfApi
{
    GetManagerFn get_manager = nullptr;
    CreateSessionFn create = nullptr;
    ReportActualFn report = nullptr;
    UpdateTargetFn update_target = nullptr;
    CloseSessionFn close = nullptr;
    bool ok = false;
};

inline const AdpfApi& GetAdpf()
{
    static const AdpfApi api = [] {
        AdpfApi a;
        void* lib = dlopen("libandroid.so", RTLD_NOW);
        if (!lib) return a;
        auto find_sym = [&](const char* n1, const char* n2) -> void* {
            void* s = dlsym(lib, n1);
            return s ? s : (n2 ? dlsym(lib, n2) : nullptr);
        };
        a.get_manager = reinterpret_cast<GetManagerFn>(
            find_sym("APerformanceHint_getManager", "APerformanceHintManager_getInstance"));
        a.create = reinterpret_cast<CreateSessionFn>(
            find_sym("APerformanceHint_createSession", "APerformanceHintManager_createSession"));
        a.report = reinterpret_cast<ReportActualFn>(
            find_sym("APerformanceHint_reportActualWorkDuration", "APerformanceHintManager_reportActualWorkDuration"));
        a.update_target = reinterpret_cast<UpdateTargetFn>(
            find_sym("APerformanceHint_updateTargetWorkDuration", "APerformanceHintManager_updateTargetWorkDuration"));
        a.close = reinterpret_cast<CloseSessionFn>(
            find_sym("APerformanceHint_closeSession", "APerformanceHintManager_closeSession"));
        a.ok = a.get_manager && a.create && a.report && a.close;
        __android_log_print(ANDROID_LOG_INFO, "StalkerPerf", "ADPF %s",
            a.ok ? "active (libandroid.so resolved)" : "unavailable on this Android API");
        return a;
    }();
    return api;
}

struct State
{
    std::mutex lock;
    std::vector<int32_t> tids;
    void* session = nullptr;
    bool dirty = false;
    int64_t target_ns = 16'666'667LL;
    std::atomic<bool> logged_topo{false};
};

inline State& GetState()
{
    static State s;
    return s;
}

inline void JoinThread()
{
    thread_local bool joined = false;
    if (joined) return;
    joined = true;

    const auto& topo = DetectTopology();
    auto& st = GetState();
    if (!st.logged_topo.exchange(true, std::memory_order_relaxed))
    {
        __android_log_print(ANDROID_LOG_INFO, "StalkerPerf",
            "CPU topology (%s): ncpu=%d split=%d big=%d(0x%X) little=%d(0x%X)",
            topo.method, topo.ncpu, int(topo.has_split), topo.nbig, topo.big_mask, topo.nlittle, topo.little_mask);
    }
    if (topo.has_split && topo.big_mask)
    {
        detail::ApplyMask(topo.big_mask, topo.ncpu);
    }

    if (!GetAdpf().ok) return;
    const int32_t tid = static_cast<int32_t>(syscall(SYS_gettid));
    std::lock_guard<std::mutex> lk(st.lock);
    if (st.tids.size() < 8 && std::find(st.tids.begin(), st.tids.end(), tid) == st.tids.end())
    {
        st.tids.push_back(tid);
        st.dirty = true;
    }
}

inline void ReportFrame(int64_t work_ns, int target_fps = 60)
{
    const auto& a = GetAdpf();
    if (!a.ok || work_ns <= 0) return;
    const int64_t desired_ns = (target_fps >= 85) ? 11'111'111LL
                             : (target_fps > 0 && target_fps <= 35) ? 33'333'333LL
                             : 16'666'667LL;
    auto& st = GetState();
    std::lock_guard<std::mutex> lk(st.lock);
    if (st.dirty && !st.tids.empty())
    {
        if (st.session) a.close(st.session);
        void* mgr = a.get_manager();
        st.target_ns = desired_ns;
        st.session = mgr ? a.create(mgr, st.tids.data(), st.tids.size(), st.target_ns) : nullptr;
        st.dirty = false;
        __android_log_print(ANDROID_LOG_INFO, "StalkerPerf", "ADPF session %s (%zu threads, target %.2f ms)",
            st.session ? "created" : "failed", st.tids.size(), double(st.target_ns) / 1e6);
    }
    if (!st.session) return;
    if (desired_ns != st.target_ns && a.update_target)
    {
        st.target_ns = desired_ns;
        a.update_target(st.session, st.target_ns);
    }
    const int64_t clamped = std::clamp<int64_t>(work_ns, 1'000'000LL, 60'000'000LL);
    a.report(st.session, clamped);
}
} // namespace oxr_perf
#else
namespace oxr_perf
{
inline void JoinThread() {}
inline void ReportFrame(long long, int = 60) {}
} // namespace oxr_perf
#endif
