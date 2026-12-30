package local.simplehomelite;

/**
 * Local sky at a Unix instant. Call when the minute changes, never per particle.
 * Azimuth increases clockwise from north. Altitude is the geometric angle to the
 * centre of the disc, with lunar parallax. The visible upper edge crosses a flat
 * horizon near -50 arcminutes (USNO standard refraction + mean semidiameter).
 */
final class Sky {
    static final double HORIZON = -50.0 / 60.0;
    private static final double RAD = Math.PI / 180.0;

    final double sunAlt, moonAlt, sunAz, moonAz;
    // Ecliptic elongation in turns: new, first quarter, full, last quarter.
    final double phase;

    static Sky at(long epochMillis) {
        return at(epochMillis,30.25,120.15);
    }

    static Sky at(long epochMillis, double latitude, double longitude) {
        if (!(Math.abs(latitude)<=90 && Math.abs(longitude)<=180))
            return at(epochMillis);
        return new Sky(epochMillis,latitude,longitude);
    }

    private static double wrap(double degrees) {
        return degrees - Math.floor(degrees / 360.0) * 360.0;
    }

    private Sky(long millis, double latitude, double longitude) {
        double sinLat=Math.sin(latitude*RAD), cosLat=Math.cos(latitude*RAD);
        // Days since J2000. UTC drives Earth's rotation, independently of the
        // TV's time zone. Approximate TT for the orbit terms in this century.
        double days = millis / 86400000.0 - 10957.5;
        double t = (days + 69.0 / 86400.0) / 36525.0;
        double theta = wrap(280.4606184 + 360.9856473663 * days + longitude) * RAD;
        double tilt = (23.43929 - 0.013004 * t) * RAD;
        double st = Math.sin(theta), ct = Math.cos(theta);
        double se = Math.sin(tilt), ce = Math.cos(tilt);

        // Low-order solar orbit and dominant lunar periodic terms from
        // Meeus, Astronomical Algorithms (2nd ed., ch. 25 and 47).
        double m = wrap(357.52911 + 35999.05029 * t) * RAD;
        double sun = wrap(280.46646 + 36000.76983 * t
                + (1.9146 - 0.0048 * t) * Math.sin(m) + 0.020 * Math.sin(2 * m));
        double d = wrap(297.85019 + 445267.11140 * t) * RAD; // mean elongation
        double a = wrap(134.96340 + 477198.86751 * t + 0.00874 * t * t) * RAD;
        double f = wrap(93.27210 + 483202.01752 * t) * RAD;  // argument of latitude
        double moon = wrap(218.31645 + 481267.88123 * t
                + 6.289 * Math.sin(a) + 1.274 * Math.sin(2*d - a)
                + 0.658 * Math.sin(2*d) + 0.214 * Math.sin(2*a)
                - 0.185 * Math.sin(m) - 0.114 * Math.sin(2*f)
                + 0.059 * Math.sin(2*d - 2*a) + 0.057 * Math.sin(2*d - m - a)
                + 0.053 * Math.sin(2*d + a) + 0.046 * Math.sin(2*d - m)
                - 0.041 * Math.sin(m - a) - 0.035 * Math.sin(d));
        double beta = (5.128 * Math.sin(f) + 0.280 * Math.sin(a + f)
                + 0.277 * Math.sin(a - f) + 0.173 * Math.sin(2*d - f)
                + 0.055 * Math.sin(2*d - a + f) + 0.046 * Math.sin(2*d - a - f)
                + 0.033 * Math.sin(2*d + f) + 0.017 * Math.sin(2*a + f)) * RAD;
        double distanceKm = 385001 - 20905 * Math.cos(a) - 3699 * Math.cos(2*d - a)
                - 2956 * Math.cos(2*d) - 570 * Math.cos(2*a);
        phase = wrap(moon - sun) / 360.0;

        // Rotate ecliptic to equatorial, then to local east/north/up.
        double solarAlt = 0, solarAz = 0, lunarAlt = 0, lunarAz = 0;
        for (int body = 0; body < 2; body++) {
            double lambda = (body == 0 ? sun : moon) * RAD;
            double cb = body == 0 ? 1 : Math.cos(beta);
            double sb = body == 0 ? 0 : Math.sin(beta);
            double x = cb * Math.cos(lambda);
            double y0 = cb * Math.sin(lambda);
            double y = ce * y0 - se * sb;
            double z = se * y0 + ce * sb;
            double east = ct * y - st * x;
            double equator = ct * x + st * y;
            double north = cosLat * z - sinLat * equator;
            double up = sinLat * z + cosLat * equator;
            // Move from Earth's centre to the surface. Solar parallax is negligible.
            if (body == 1) up -= 6371.0 / distanceKm;
            double alt = Math.atan2(up, Math.sqrt(north*north + east*east)) / RAD;
            double az = wrap(Math.atan2(east, north) / RAD);
            if (body == 0) {
                solarAlt = alt;
                solarAz = az;
            } else {
                lunarAlt = alt;
                lunarAz = az;
            }
        }
        sunAlt = solarAlt;
        sunAz = solarAz;
        moonAlt = lunarAlt;
        moonAz = lunarAz;
    }
}
