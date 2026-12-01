package dev.kevin.kevbagage.domain.campaign

/**
 * La route figée (voir [LevelCodec]). Les quatre premiers niveaux sont faits main ; les suivants ont été
 * générés puis choisis par l'outil `FigerNiveaux` (tests JVM, `KEV_FIGER=1`) pour suivre la courbe de
 * difficulté, et recopiés ici : ils ne changent plus, même si le générateur évolue.
 */
internal object CampaignData {
    val LEVELS: List<String> =
        listOf(
            // 1. Un geste : la malle glisse dans le coffre vide.
            "..../..WW/..CC|V000100111",
            // 2. Tourner : deux sacs en L, le second doit faire un demi-tour.
            "...../..WWW/..CCC|S0001001;B0001001",
            // 3. Annuler : la natte mal posée en travers bloque le carton.
            "...../..WWW/..CCC/..CCC|N1001020;C000100111;V10010",
            // 4. La galerie : la natte roulée voyage sur le toit.
            "GGGG./...../..WWW/..CCC|N100102030;S000011121;V00010",
            // 5. 4 bagages, réussite pressée 0.698, solutions 2
            "GGGG./...../..WWW/..CCC|C00010;C00010;S0000111;S0001011",
            // 6. 4 bagages, réussite pressée 0.940, solutions 16
            ".GGG./...../..WWW/..CCC/..CCC|B1001001;S3100111;N0001020;N1000102",
            // 7. 4 bagages, réussite pressée 0.658, solutions 8
            "GGGG./...../..WWW/..CCC|V00010;S2100111;B0001001;C00010",
            // 8. 4 bagages, réussite pressée 0.550, solutions 1
            "GGGG./...../..WWW/..CCC|N1001020;N0001020;C10010;C10010",
            // 9. 4 bagages, réussite pressée 0.535, solutions 2
            "GGGG./...../..WWW/..CCC|V10010;N1001020;C00010;N0001020",
            // 10. 5 bagages, réussite pressée 0.253, solutions 8
            ".GGG./...../..WWW/..CCC/..CCC|C10010;C10010;N1001020;S3001001;C00001",
            // 11. 7 bagages, réussite pressée 0.540, solutions 366
            "GGGGG./....../..WWWW/..CCCC/..CCCC|V10010;N1000102;F00010;V10001;N1001020;C10010;N0001020",
            // 12. 6 bagages, réussite pressée 0.548, solutions 186
            ".GGGG./....../..WWWW/..CCCC/..CCC.|B0001011;B000011121;V10010;C10010;V00010;F00010",
            // 13. 6 bagages, réussite pressée 0.515, solutions 132
            ".GGGGG/....../..WWW./..CCCC/..CCCC|N0001020;C00001;V10001;F0001020;C000100111;C10010",
            // 14. 6 bagages, réussite pressée 0.468, solutions 159
            ".GGGG./....../..WWWW/..CCCC/..CCC.|V10001;C10001;F00010;S0001001;S120011121;C00010",
            // 15. 5 bagages, réussite pressée 0.100, solutions 2
            ".GGGGG/....../..WWW./..CCCC/..CCCC|F000100111;B300010212;B3100111;F10010;N1001020",
            // 16. 6 bagages, réussite pressée 0.575, solutions 41
            ".GGGG./....../..WWWW/..CCCC/..CCC.|F00010;N1001020;C00010;C00001;C000100111;C10001",
            // 17. 7 bagages, réussite pressée 0.333, solutions 999
            "GGGGG./....../..WWWW/..CCCC/..CCCC|C10001;V10010;F00010;V10010;B1001001;N1001020;S1100111",
            // 18. 6 bagages, réussite pressée 0.288, solutions 42
            ".GGGG./....../..WWWW/..CCCC/..CCC.|C10010;V00010;F000102021;N0000102;V10010;C00010",
            // 19. 6 bagages, réussite pressée 0.245, solutions 36
            "GGGGG./....../..WWWW/..CCCC/..CCCC|F300100102;N1001020;C10010;C000100111;V00010;C10001",
            // 20. 5 bagages, réussite pressée 0.100, solutions 2
            ".GGGGG/....../..WWW./..CCCC/..CCCC|V00010;F000100111;S100010212;S0100111;F0001020",
            // 21. 8 bagages, réussite pressée 0.400, solutions 999
            "GGGGG./.GGGG./....../..WWWW/..CCCC/..CCCC|S0001011;C00010;C00010;V10001;N0001020;V000100111;V10001;P0000102",
            // 22. 9 bagages, réussite pressée 0.370, solutions 999
            ".GGGGG/.GGGG./....../..WWW./..CCCC/..CCCC|C00010;S1100111;C00010;S0000111;V10010;C00010;C10010;P00001;V10010",
            // 23. 7 bagages, réussite pressée 0.333, solutions 69
            ".GGGGG/.GGGG./....../..WWW./..CCCC/..CCCC|B1000111;V000100111;P2000111;C10010;V00010;N000102030;V00010",
            // 24. 8 bagages, réussite pressée 0.288, solutions 150
            ".GGGGG/.GGGG./....../..WWW./..CCCC/..CCCC|C00010;C00010;S0001001;V000100111;S3100111;C00001;C00010;P10001",
            // 25. 7 bagages, réussite pressée 0.040, solutions 16
            ".GGGGG/.GGGG./....../..WWW./..CCCC/..CCCC|C00010;C10010;F000102030;S1000111;B2001011;P10010;S200011102",
            // 26. 9 bagages, réussite pressée 0.400, solutions 999
            "GGGGG./.GGGG./....../..WWWW/..CCCC/..CCCC|S300101112;V10001;B1100111;V00001;C00010;V10001;V00010;V00010;P00010",
            // 27. 7 bagages, réussite pressée 0.185, solutions 44
            ".GGGGG/.GGGG./....../..WWW./..CCCC/..CCCC|S020011121;B3001001;P2100111;V00010;V10001;S200102011;V10010",
            // 28. 7 bagages, réussite pressée 0.148, solutions 120
            ".GGGGG/.GGGG./....../..WWW./..CCCC/..CCCC|S2100111;V00010;S1001011;P10001;S0000111;B0001001;C000100111",
            // 29. 9 bagages, réussite pressée 0.115, solutions 700
            "GGGGG./.GGGG./....../..WWWW/..CCCC/..CCCC|V10001;C10010;C00010;C00010;P100102030;V00001;C00010;V10010;N0001020",
            // 30. 7 bagages, réussite pressée 0.040, solutions 72
            ".GGGGG/.GGGG./....../..WWW./..CCCC/..CCCC|F1001001;V10001;C10001;S010110212;V00010;P0001011;B010011121",
            // 31. 8 bagages, réussite pressée 0.313, solutions 204
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|N0001020;N0001020;S3001001;S0001001;B2100111;B0100111;P100102030;D1000102",
            // 32. 8 bagages, réussite pressée 0.273, solutions 74
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|S2100111;D100102030;N0001020;N1001020;N1000102;S0001001;N1001020;P0000102",
            // 33. 7 bagages, réussite pressée 0.238, solutions 8
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|V000100111;N1000102;D000100111;N0001020;P000100111;N1001020;C000100111",
            // 34. 8 bagages, réussite pressée 0.215, solutions 180
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|B3001001;N0001020;N1001020;N0001020;D210110212;S3000111;B3001011;P0000111",
            // 35. 7 bagages, réussite pressée 0.025, solutions 16
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|F1001020;B100101121;N0001020;P100102030;S200011121;S3001011;D110110212",
            // 36. 8 bagages, réussite pressée 0.288, solutions 54
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|N1001020;N0001020;D000100111;N1001020;N1001020;B3000111;B1100111;P2001001",
            // 37. 8 bagages, réussite pressée 0.128, solutions 54
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|B1001011;B300010212;N0001020;B2001011;P3001001;N1001020;N0001020;D0001020",
            // 38. 8 bagages, réussite pressée 0.108, solutions 60
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|P1000111;S2100111;N0001020;N0000102;B0100111;B0001001;N0001020;D300011102",
            // 39. 7 bagages, réussite pressée 0.078, solutions 5
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|N1001020;P000102030;B200101112;D100102030;N0001020;B210011121;B3001001",
            // 40. 7 bagages, réussite pressée 0.025, solutions 3
            "GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|S210110212;N0001020;F1001020;D010011121;N1001020;P200011102;C000100111",
            // 41. 7 bagages, réussite pressée 0.125, solutions 144
            "GGGGGG./GGGGGG./......./..WWWWW/..CCCCC/..CCCCC|B00010200102;D0000102;C000100111;N0000102;F000100111;B00010011121;S3001011",
            // 42. 8 bagages, réussite pressée 0.108, solutions 202
            "GGGGGG./GGGGGG./......./..WWWWW/..CCCCC/..CCCCC|S20001110212;S300102011;N1001020;F1000102;D3100111;S0100111;S1001001;" +
                "N1001020",
            // 43. 7 bagages, réussite pressée 0.098, solutions 126
            "GGGGGG./GGGGGG./......./..WWWWW/..CCCCC/..CCCCC|V000100111;S31020011121;N1001020;C000100111;D010110212;B1001001;F000100111",
            // 44. 8 bagages, réussite pressée 0.085, solutions 76
            ".GGGGGG/.GGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCC.|D320011121;B0000111;B0001001;S10010203021;B3001001;F0001011;" +
                "N1001020;S20010011102",
            // 45. 8 bagages, réussite pressée 0.010, solutions 4
            ".GGGGGG/.GGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCC.|B110011102;P000011112;S1001001;D000100111;F1001020;S010200111;" +
                "B100011121;B3000111",
            // 46. 7 bagages, réussite pressée 0.118, solutions 126
            "GGGGGG./GGGGGG./......./..WWWWW/..CCCCC/..CCCCC|N1001020;S2001011;D100010212;C000100111;B10010011121;V000100111;F000100111",
            // 47. 7 bagages, réussite pressée 0.053, solutions 76
            "GGGGGG./GGGGGG./......./..WWWWW/..CCCCC/..CCCCC|B10010011102;S00010011121;F1000102;D210110212;B1100111;N1000102;S200102011",
            // 48. 8 bagages, réussite pressée 0.043, solutions 154
            "GGGGGG./GGGGGG./......./..WWWWW/..CCCCC/..CCCCC|D3001001;F0001020;B20010011121;N0000102;B1001011;N0001020;B2100111;" +
                "S100101121",
            // 49. 8 bagages, réussite pressée 0.030, solutions 372
            ".GGGGGG/.GGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCC.|F10010200111;S10010200111;S0100111;D0000111;B1001001;S2100111;" +
                "B000011112;B3100111",
            // 50. 8 bagages, réussite pressée 0.010, solutions 10
            ".GGGGGG/.GGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCC.|S3100111;B3001001;P100011112;S110200111;S30010201121;F0001020;" +
                "S300011121;D0000102",
            // 51. 9 bagages, réussite pressée 0.080, solutions 423
            "GGGGGGG/.GGGGG./......./..WWWWW/..CCCCC/..CCCCC/..CCCCC|N1001020;S1001011;N0001020;B2100111;N100010203;F1001020;" +
                "D10010200111;P33001112131;B0001001",
            // 52. 10 bagages, réussite pressée 0.068, solutions 999
            "GGGGGGG/.GGGGG./......./..WWWWW/..CCCCC/..CCCCC/..CCCCC|F0001001;S3001011;B3100111;B1001001;V000100111;B1001011;" +
                "D2100111;P200102021;S3000111;N1001020",
            // 53. 8 bagages, réussite pressée 0.065, solutions 12
            ".GGGGGG/GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|B20010110212;S32030011121;D1001020;N1001020;B310011121;F2001001;" +
                "P3001011;B10001112131",
            // 54. 8 bagages, réussite pressée 0.058, solutions 15
            "GGGGGGG/.GGGGG./......./..WWWWW/..CCCCC/..CCCCC/..CCCCC|S100101121;B32030011121;P100102001;D000100111;N0001020;" +
                "V000100111;B220011121;F000010203",
            // 55. 8 bagages, réussite pressée 0.005, solutions 4
            "GGGGGGG/.GGGGG./......./..WWWWW/..CCCCC/..CCCCC/..CCCCC|S000101121;D020011121;B110200111;S000102011;B0001011;P000010203;" +
                "D200011102;F10010203031",
            // 56. 8 bagages, réussite pressée 0.080, solutions 16
            ".GGGGGG/GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|N1001020;S000101121;P0001011;F01020011121;D1001020;B200011121;" +
                "S200011121;S21001110212",
            // 57. 8 bagages, réussite pressée 0.033, solutions 6
            ".GGGGGG/GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|B20010200111;D0000102;F1100111;C000100111;B20001020313;P1000102;" +
                "S000101121;C000100111",
            // 58. 9 bagages, réussite pressée 0.025, solutions 999
            ".GGGGGG/GGGGGG./......./..WWWW./..CCCCC/..CCCCC/..CCCCC|B0100111;D1100111;S1100111;B10010200111;B0001001;P1000111;" +
                "S000011102;C000100111;F0001001",
            // 59. 8 bagages, réussite pressée 0.018, solutions 20
            "GGGGGGG/.GGGGG./......./..WWWWW/..CCCCC/..CCCCC/..CCCCC|B300010212;S0001011;D020011121;F000102011;S01020011121;" +
                "P00010011121;C000100111;S1001001",
            // 60. 8 bagages, réussite pressée 0.005, solutions 5
            "GGGGGGG/.GGGGG./......./..WWWWW/..CCCCC/..CCCCC/..CCCCC|S000101121;N1001020;P200100102;B3001001;F00010200111;" +
                "D11011021222;B0001011;D31001110212",
        )
}
