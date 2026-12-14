package com.yxt.clock;

/**
 * 离线农历 / 干支推算，覆盖 1900-2100（含闰月）。
 * 干支年按农历年、干支月按农历月（不做节气分界）、干支日按儒略日推算。
 */
public final class Lunar {

    private static final int[] INFO = {
            0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2, // 1900-1909
            0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977, // 1910-1919
            0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970, // 1920-1929
            0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950, // 1930-1939
            0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557, // 1940-1949
            0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0, // 1950-1959
            0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0, // 1960-1969
            0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6, // 1970-1979
            0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570, // 1980-1989
            0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0, // 1990-1999
            0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5, // 2000-2009
            0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930, // 2010-2019
            0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530, // 2020-2029
            0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45, // 2030-2039
            0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0, // 2040-2049
            0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0, // 2050-2059
            0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4, // 2060-2069
            0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0, // 2070-2079
            0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160, // 2080-2089
            0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252, // 2090-2099
            0x0d520                                                                                    // 2100
    };

    private static final String[] MONTH_NAMES = {"正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "冬", "腊"};

    private static final String[] DAY_NAMES = {
            "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
            "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
            "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    };

    private static final String GAN = "甲乙丙丁戊己庚辛壬癸";
    private static final String ZHI = "子丑寅卯辰巳午未申酉戌亥";

    public static final class Info {
        public int lunarYear;
        public int month;
        public int day;
        public boolean leapMonth;
        /** 农历丙午年冬月初六 */
        public String lunarText = "";
        /** 丙午年庚子月壬戌日 */
        public String ganzhiText = "";
    }

    private Lunar() {
    }

    private static int leapMonth(int y) {
        return INFO[y - 1900] & 0xf;
    }

    private static int leapDays(int y) {
        if (leapMonth(y) == 0) {
            return 0;
        }
        return (INFO[y - 1900] & 0x10000) != 0 ? 30 : 29;
    }

    private static int monthDays(int y, int m) {
        return (INFO[y - 1900] & (0x10000 >> m)) != 0 ? 30 : 29;
    }

    private static int yearDays(int y) {
        int sum = 0;
        for (int m = 1; m <= 12; m++) {
            sum += monthDays(y, m);
        }
        return sum + leapDays(y);
    }

    private static int julianDay(int y, int m, int d) {
        int a = (14 - m) / 12;
        int yy = y + 4800 - a;
        int mm = m + 12 * a - 3;
        return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045;
    }

    public static Info of(int year, int month, int dayOfMonth) {
        Info info = new Info();
        int offset = julianDay(year, month, dayOfMonth) - julianDay(1900, 1, 31);

        int ly = 1900;
        while (ly < 2101 && offset >= yearDays(ly)) {
            offset -= yearDays(ly);
            ly++;
        }
        int lm = 1;
        boolean leap = false;
        while (lm <= 12) {
            int dim = leap ? leapDays(ly) : monthDays(ly, lm);
            if (offset < dim) {
                break;
            }
            offset -= dim;
            if (leap) {
                leap = false;
                lm++;
            } else if (leapMonth(ly) == lm) {
                leap = true;
            } else {
                lm++;
            }
        }
        if (lm > 12) {
            lm = 12;
        }
        info.lunarYear = ly;
        info.month = lm;
        info.day = offset + 1;
        info.leapMonth = leap;

        int yearGan = mod(ly - 4, 60) % 10;
        int yearZhi = mod(ly - 4, 60) % 12;
        int monthGan = (yearGan * 2 + lm + 1) % 10;
        int monthZhi = (lm + 1) % 12;
        int dayGan = (julianDay(year, month, dayOfMonth) + 49) % 60;
        int dayZhi = dayGan % 12;
        dayGan = dayGan % 10;

        String monthName = (leap ? "闰" : "") + MONTH_NAMES[lm - 1] + "月";
        String dayName = DAY_NAMES[Math.max(0, Math.min(29, info.day - 1))];

        info.lunarText = "农历" + GAN.charAt(yearGan) + ZHI.charAt(yearZhi) + "年" + monthName + dayName;
        info.ganzhiText = "" + GAN.charAt(yearGan) + ZHI.charAt(yearZhi) + "年"
                + GAN.charAt(monthGan) + ZHI.charAt(monthZhi) + "月"
                + GAN.charAt(dayGan) + ZHI.charAt(dayZhi) + "日";
        return info;
    }

    private static int mod(int a, int n) {
        int r = a % n;
        return r < 0 ? r + n : r;
    }
}
