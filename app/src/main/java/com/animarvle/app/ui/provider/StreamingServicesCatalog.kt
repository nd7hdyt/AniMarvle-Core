package com.animarvle.app.ui.provider

import androidx.annotation.DrawableRes
import com.animarvle.app.R

data class StreamingServiceItem(
    val id: String,
    val name: String,
    val tmdbProviderId: String,
    @DrawableRes val localDrawableRes: Int = 0,
    val logoPath: String? = null,
    val region: String = "US"
)

object StreamingServicesCatalog {
    val items: List<StreamingServiceItem> = listOf(
        StreamingServiceItem(
            id = "svc_1",
            name = "Netflix",
            tmdbProviderId = "8",
            localDrawableRes = R.drawable.ic_provider_netflix_badge,
            logoPath = "/rK1KljqmbvO9HQa1PBFLILWah72.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_2",
            name = "Amazon Prime",
            tmdbProviderId = "9",
            localDrawableRes = R.drawable.ic_provider_prime_badge,
            logoPath = "/gMZdpavHmxFNnLpMHwVxfqeux2g.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_3",
            name = "Disney Plus",
            tmdbProviderId = "337",
            localDrawableRes = R.drawable.ic_provider_disney_badge,
            logoPath = "/5eZ872CghnHFLB1j8grszbrx0dx.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_4",
            name = "Apple TV",
            tmdbProviderId = "350",
            localDrawableRes = R.drawable.ic_provider_appletv_badge,
            logoPath = "/v9SnyvYt0U3KGgBH3Sbh3z4yODe.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_5",
            name = "Crunchyroll",
            tmdbProviderId = "283",
            localDrawableRes = R.drawable.ic_provider_crunchyroll_badge,
            logoPath = "/uFL3c4Cq8M6WoLymlC5Y8bmGytV.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_6",
            name = "HBO Max",
            tmdbProviderId = "1899",
            localDrawableRes = R.drawable.ic_provider_max_badge,
            logoPath = "/skypuy7SXuugIQeYg0IglmzoKaS.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_7",
            name = "Paramount Plus",
            tmdbProviderId = "531",
            localDrawableRes = R.drawable.ic_provider_paramount_badge,
            logoPath = "/pkx3klJlwW5JdtaulvDx6hDNtch.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_8",
            name = "Filmtap",
            tmdbProviderId = "2782",
            localDrawableRes = R.drawable.ic_provider_filmtap_badge,
            logoPath = "/jaekUwv4s9rVc0GvQhsnwDp82MA.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_9",
            name = "Plex",
            tmdbProviderId = "538",
            localDrawableRes = R.drawable.ic_provider_plex_badge,
            logoPath = "/blAEhvx3XX8sV0fFVFk88FFjubs.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_10",
            name = "Sun Nxt",
            tmdbProviderId = "309",
            localDrawableRes = R.drawable.ic_provider_sun_nxt_badge,
            logoPath = "/1T9VcLknesOZZen9ZgLfcDdm5Ys.png",
            region = "IN"
        ),
        StreamingServiceItem(
            id = "svc_11",
            name = "GuideDoc",
            tmdbProviderId = "100",
            localDrawableRes = R.drawable.ic_provider_guidedoc_badge,
            logoPath = "/zlgqOma3er9QTv5r8g4nhkZCqeN.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_12",
            name = "Jolt Film",
            tmdbProviderId = "2330",
            localDrawableRes = R.drawable.ic_provider_jolt_film_badge,
            logoPath = "/br5xAl9fUmssOElX3ENWvymUtGx.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_13",
            name = "Rakuten TV",
            tmdbProviderId = "35",
            localDrawableRes = R.drawable.ic_provider_rakuten_tv_badge,
            logoPath = "/872dfVu1biZISJ8rO143CZZutPR.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_14",
            name = "FOUND TV",
            tmdbProviderId = "2478",
            localDrawableRes = R.drawable.ic_provider_found_tv_badge,
            logoPath = "/2hAu4MUecOOMTtrlJ3XEqB4dhZr.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_15",
            name = "Hayu",
            tmdbProviderId = "296",
            localDrawableRes = R.drawable.ic_provider_hayu_badge,
            logoPath = "/7j9bf0UmdxxmZtPsLggYLnGqrqS.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_16",
            name = "Sky Go",
            tmdbProviderId = "29",
            localDrawableRes = R.drawable.ic_provider_sky_go_badge,
            logoPath = "/1Yvl9eP3pmktqChitnFhHJHcBtX.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_17",
            name = "Curiosity Stream",
            tmdbProviderId = "190",
            localDrawableRes = R.drawable.ic_provider_curiosity_stream_badge,
            logoPath = "/oPrhlrmvdq8QDWVXgHLAZz8B2Of.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_18",
            name = "Eventive",
            tmdbProviderId = "677",
            localDrawableRes = R.drawable.ic_provider_eventive_badge,
            logoPath = "/3TLkIBBnZQ9KdjIjWU7NdqXincI.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_19",
            name = "MUBI",
            tmdbProviderId = "11",
            localDrawableRes = R.drawable.ic_provider_mubi_badge,
            logoPath = "/k7iSlvgWzZuO4zU5PcBjhABMuia.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_20",
            name = "Blood Stream",
            tmdbProviderId = "0",
            localDrawableRes = R.drawable.ic_provider_blood_stream_badge,
            logoPath = null,
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_21",
            name = "Cultpix",
            tmdbProviderId = "692",
            localDrawableRes = R.drawable.ic_provider_cultpix_badge,
            logoPath = "/hBR1NB5z52BHMqowq0TgZqMcDBv.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_22",
            name = "DOCSVILLE",
            tmdbProviderId = "475",
            localDrawableRes = R.drawable.ic_provider_docsville_badge,
            logoPath = "/enoyK3NBsSCTpaJJJIR5x28mWHN.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_23",
            name = "KableOne",
            tmdbProviderId = "2603",
            localDrawableRes = R.drawable.ic_provider_kableone_badge,
            logoPath = "/tXSfA8awn62PUBbGIGhejrTPwiG.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_24",
            name = "CaixaForum+",
            tmdbProviderId = "2620",
            localDrawableRes = R.drawable.ic_provider_caixaforumplus_badge,
            logoPath = "/5BBtkfnbubfLyPXDtscrgQHg1cq.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_25",
            name = "Shahid VIP",
            tmdbProviderId = "1715",
            localDrawableRes = R.drawable.ic_provider_shahid_vip_badge,
            logoPath = "/vmBE15FtFOa5RDcH5LEy5TftBLI.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_26",
            name = "Artiflix",
            tmdbProviderId = "2623",
            localDrawableRes = R.drawable.ic_provider_artiflix_badge,
            logoPath = "/hO4tZhtSJ7VrVnJusimkY3MltSx.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_27",
            name = "Now TV",
            tmdbProviderId = "39",
            localDrawableRes = R.drawable.ic_provider_now_tv_badge,
            logoPath = "/oFAnvlaEW2KT6J7XM0DXjlWqKu9.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_28",
            name = "Takflix",
            tmdbProviderId = "1771",
            localDrawableRes = R.drawable.ic_provider_takflix_badge,
            logoPath = "/exmycQN7BOW3d2Br5SGAQ1BMqjq.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_29",
            name = "WOW Presents",
            tmdbProviderId = "30",
            localDrawableRes = R.drawable.ic_provider_wow_presents_badge,
            logoPath = "/2o26YwA7tXQ7I6CSrMvO9Rj4oNi.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_30",
            name = "Artify",
            tmdbProviderId = "2685",
            localDrawableRes = R.drawable.ic_provider_artify_badge,
            logoPath = "/j6yqJltFxcDIrWB9bBJ2TDQQC8X.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_31",
            name = "Magellan TV",
            tmdbProviderId = "551",
            localDrawableRes = R.drawable.ic_provider_magellan_tv_badge,
            logoPath = "/hyo2pwkoGKt5Erpz9TfgNQbN8uq.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_32",
            name = "BroadwayHD",
            tmdbProviderId = "554",
            localDrawableRes = R.drawable.ic_provider_broadwayhd_badge,
            logoPath = "/aPhfGJf1ilFprLhUvpuBpkpHoO.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_33",
            name = "Pijama Films",
            tmdbProviderId = "2765",
            localDrawableRes = R.drawable.ic_provider_pijama_films_badge,
            logoPath = "/fy6GVs6ZtKluakv0Z5nuLesmTqx.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_34",
            name = "Dekkoo",
            tmdbProviderId = "444",
            localDrawableRes = R.drawable.ic_provider_dekkoo_badge,
            logoPath = "/pqiY6w53xNELS5Y16pYQYvCxgE.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_35",
            name = "Filmzie",
            tmdbProviderId = "559",
            localDrawableRes = R.drawable.ic_provider_filmzie_badge,
            logoPath = "/6tVbNdx7Yzvi6LThNW5Wo1yov6A.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_36",
            name = "JustWatch TV Plus",
            tmdbProviderId = "2785",
            localDrawableRes = R.drawable.ic_provider_justwatchtvplus_badge,
            logoPath = "/bSAgNVOaVZcmdts8TZSp0nYxsD3.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_37",
            name = "True Story",
            tmdbProviderId = "567",
            localDrawableRes = R.drawable.ic_provider_true_story_badge,
            logoPath = "/4lNWw9zxVHvoxbas6SAO8X6J03f.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_38",
            name = "Channel 4",
            tmdbProviderId = "103",
            localDrawableRes = R.drawable.ic_provider_channel_4_badge,
            logoPath = "/kMT8p43W3BsXBe9mqCIPDNepser.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_39",
            name = "DocAlliance Films",
            tmdbProviderId = "569",
            localDrawableRes = R.drawable.ic_provider_docalliance_films_badge,
            logoPath = "/dAna3PsNLAzPDJkEKWYzMlj94jF.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_40",
            name = "BBC iPlayer",
            tmdbProviderId = "38",
            localDrawableRes = R.drawable.ic_provider_bbc_iplayer_badge,
            logoPath = "/vi6XJCpJ9GpAPD3rDSRzMC812Z.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_41",
            name = "Hoichoi",
            tmdbProviderId = "315",
            localDrawableRes = R.drawable.ic_provider_hoichoi_badge,
            logoPath = "/8dgAD4EzQWMsyudVwWCFg19998L.png",
            region = "IN"
        ),
        StreamingServiceItem(
            id = "svc_42",
            name = "MovieMe",
            tmdbProviderId = "2565",
            localDrawableRes = R.drawable.ic_provider_movieme_badge,
            logoPath = "/pxmDUtLdaSCek4LUwme4h7wfsC9.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_43",
            name = "Pluto TV",
            tmdbProviderId = "300",
            localDrawableRes = R.drawable.ic_provider_pluto_badge,
            logoPath = "/fN4czqaMQNLeF6sSSIjGbAWzvwK.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_44",
            name = "Discovery+",
            tmdbProviderId = "524",
            localDrawableRes = R.drawable.ic_provider_discoveryplus_badge,
            logoPath = "/8B7fVLDHbdZAv7JcZSTqFLVchUq.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_45",
            name = "BFI Player",
            tmdbProviderId = "224",
            localDrawableRes = R.drawable.ic_provider_bfi_player_badge,
            logoPath = "/waBWwU3aoY1IoypolMtDX4GOVDD.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_46",
            name = "Brew",
            tmdbProviderId = "2736",
            localDrawableRes = R.drawable.ic_provider_brew_badge,
            logoPath = "/mwGw3KrIZxnACdeojp2a5cO41hi.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_47",
            name = "Univer Video",
            tmdbProviderId = "1860",
            localDrawableRes = R.drawable.ic_provider_univer_video_badge,
            logoPath = "/nFOHylv7fSm5fEyTMBWxSwUwv4u.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_48",
            name = "ITVX",
            tmdbProviderId = "41",
            localDrawableRes = R.drawable.ic_provider_itvx_badge,
            logoPath = "/nIViE3wOPV5Jyv45T7hetHyG6iS.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_49",
            name = "Runtime",
            tmdbProviderId = "1875",
            localDrawableRes = R.drawable.ic_provider_runtime_badge,
            logoPath = "/erEYCN3EGN4yzcRvix2DunZLxHE.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_50",
            name = "UKTV Play",
            tmdbProviderId = "0",
            localDrawableRes = R.drawable.ic_provider_uktv_play_badge,
            logoPath = null,
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_51",
            name = "5",
            tmdbProviderId = "333",
            localDrawableRes = R.drawable.ic_provider_5_badge,
            logoPath = "/3qOFvgbW0uVNL8kIIAmWHzs9Oqp.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_52",
            name = "Arte",
            tmdbProviderId = "234",
            localDrawableRes = R.drawable.ic_provider_arte_badge,
            logoPath = "/ieo2l4zOaljYqJNGxWY8jWryld5.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_53",
            name = "YouTube Premium",
            tmdbProviderId = "188",
            localDrawableRes = R.drawable.ic_provider_youtube_badge,
            logoPath = "/eWHpKZihdiY617s5LipWJWvN28U.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_54",
            name = "Curzon Home Cinema",
            tmdbProviderId = "189",
            localDrawableRes = R.drawable.ic_provider_curzon_home_cinema_badge,
            logoPath = "/4YC38wgKDkaL2NQiujnUFRt9VIB.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_55",
            name = "STV Player",
            tmdbProviderId = "593",
            localDrawableRes = R.drawable.ic_provider_stv_player_badge,
            logoPath = "/gtrodk4KHe58sQU7RcF1qAOb6Gc.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_56",
            name = "Now TV Cinema",
            tmdbProviderId = "591",
            localDrawableRes = R.drawable.ic_provider_now_tv_cinema_badge,
            logoPath = "/hlfGtOZsbFw8jwVwDaFPUbaKgrq.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_57",
            name = "Channel 4 Plus",
            tmdbProviderId = "2311",
            localDrawableRes = R.drawable.ic_provider_channel_4_plus_badge,
            logoPath = "/6ron8462ruFFcDV4kkqqpbNQue8.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_58",
            name = "Shudder",
            tmdbProviderId = "99",
            localDrawableRes = R.drawable.ic_provider_shudder_badge,
            logoPath = "/58O6yqUFM6qoOiBNAddJs7xNKc.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_59",
            name = "Acorn TV",
            tmdbProviderId = "87",
            localDrawableRes = R.drawable.ic_provider_acorn_tv_badge,
            logoPath = "/3aWmgZsNAqdOt8ClxIFT4pnmHrM.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_60",
            name = "W4free",
            tmdbProviderId = "615",
            localDrawableRes = R.drawable.ic_provider_w4free_badge,
            logoPath = "/3XTbpzJxwxN3LustLKmrTp8Hi3W.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_61",
            name = "YouTube Free",
            tmdbProviderId = "235",
            localDrawableRes = R.drawable.ic_provider_youtube_free_badge,
            logoPath = "/gqaJWT5oFiJyVDojVLYRSFPbhQ1.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_62",
            name = "ITVX Premium",
            tmdbProviderId = "2300",
            localDrawableRes = R.drawable.ic_provider_itvx_premium_badge,
            logoPath = "/nIViE3wOPV5Jyv45T7hetHyG6iS.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_63",
            name = "Flix Premiere",
            tmdbProviderId = "432",
            localDrawableRes = R.drawable.ic_provider_flix_premiere_badge,
            logoPath = "/at8MF92qAXgKtYNp883j4BLtT5T.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_64",
            name = "Revry",
            tmdbProviderId = "473",
            localDrawableRes = R.drawable.ic_provider_revry_badge,
            logoPath = "/emSd1j9jOjNzUA2iTKk8qRSvcjs.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_65",
            name = "MovieSaints",
            tmdbProviderId = "562",
            localDrawableRes = R.drawable.ic_provider_moviesaints_badge,
            logoPath = "/kFk4puSITzflhhcH0dUJNId022S.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_66",
            name = "Klassiki",
            tmdbProviderId = "1793",
            localDrawableRes = R.drawable.ic_provider_klassiki_badge,
            logoPath = "/cgfAUbWv7QcVkf9LZw07FjnuFv7.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_67",
            name = "S4C Clic",
            tmdbProviderId = "2663",
            localDrawableRes = R.drawable.ic_provider_s4c_clic_badge,
            logoPath = "/ohmigOUcabzJkvfl4TchYOrs3k2.png",
            region = "GB"
        ),
        StreamingServiceItem(
            id = "svc_68",
            name = "Stupid Co",
            tmdbProviderId = "2479",
            localDrawableRes = R.drawable.ic_provider_stupid_co_badge,
            logoPath = "/hmQNNQmYzIWWdzPXdXIKajmQI4w.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_69",
            name = "Kocowa",
            tmdbProviderId = "464",
            localDrawableRes = R.drawable.ic_provider_kocowa_badge,
            logoPath = "/tUXhi1QnIhdoPOTFUKKTrshUuiV.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_70",
            name = "Tubi TV",
            tmdbProviderId = "73",
            localDrawableRes = R.drawable.ic_provider_tubi_tv_badge,
            logoPath = "/9dEuvA8wg5TSeFBZlPxSVxFdimJ.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_71",
            name = "ARROW",
            tmdbProviderId = "529",
            localDrawableRes = R.drawable.ic_provider_arrow_badge,
            logoPath = "/uVhUzKH7taAxHZGrRMZ4IqIbQxe.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_72",
            name = "Amazon MX Player",
            tmdbProviderId = "1898",
            localDrawableRes = R.drawable.ic_provider_amazon_mx_player_badge,
            logoPath = "/46U3TOB3PhVDjA7qaFOuYSaGMiq.png",
            region = "IN"
        ),
        StreamingServiceItem(
            id = "svc_73",
            name = "Peacock",
            tmdbProviderId = "386",
            localDrawableRes = R.drawable.ic_provider_peacock_badge,
            logoPath = "/a1UIdq5BrkcAxnxcUhFsNbXnxeu.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_74",
            name = "Hulu",
            tmdbProviderId = "15",
            localDrawableRes = R.drawable.ic_provider_hulu_badge,
            logoPath = "/44uAnmSqvA4yBOdbPWN8YgQHjWm.png",
            region = "US"
        ),
        StreamingServiceItem(
            id = "svc_75",
            name = "fuboTV",
            tmdbProviderId = "257",
            localDrawableRes = R.drawable.ic_provider_fubo_badge,
            logoPath = "/3wF8xISfVlcrc8X3jaa3uMUFGAr.png",
            region = "US"
        ),
    )
}
