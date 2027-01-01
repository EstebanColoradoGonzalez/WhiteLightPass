namespace WhiteLightPassDesktop.Tests.Access;

using System;
using System.Collections.Generic;

/// <summary>A clock that says how long each measurement took, whatever the real time was.</summary>
/// <param name="measurements">What each one takes, in order. Then, one second: a slow device, with few passes.</param>
internal sealed class FakeClock(params TimeSpan[] measurements) : TimeProvider
{
    private readonly Queue<TimeSpan> _measurements = new(measurements);
    private long _now;
    private bool _isMeasuring;

    public int MeasurementCount { get; private set; }

    public override long TimestampFrequency => TimeSpan.TicksPerSecond;

    public override long GetTimestamp()
    {
        if (_isMeasuring)
        {
            _now += (_measurements.TryDequeue(out TimeSpan next) ? next : TimeSpan.FromSeconds(1)).Ticks;
            MeasurementCount++;
        }

        _isMeasuring = !_isMeasuring;
        return _now;
    }
}
