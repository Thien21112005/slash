"""SLASH.exe palette: the in-game neon colors (game/Palette.kt) plus darker and lighter steps
for shading. Every ramp goes from darkest to lightest."""

from pixel import hex_color

INK = hex_color("#0B0716")  # background, outlines
INK_2 = hex_color("#1A1030")
INK_3 = hex_color("#2B1F47")
WHITE = hex_color("#FFFFFF")
TEXT = hex_color("#E8E6F0")
GREY = hex_color("#6B6680")
GREY_LIGHT = hex_color("#A39EB8")

CYAN = [hex_color("#0A3A52"), hex_color("#11789C"), hex_color("#1FB8D6"), hex_color("#2EF2FF"), hex_color("#B4FCFF")]
MAGENTA = [hex_color("#4A0A40"), hex_color("#8E1474"), hex_color("#D11FB0"), hex_color("#FF2BD6"), hex_color("#FFA6F0")]
VIOLET = [hex_color("#1E1045"), hex_color("#3B2290"), hex_color("#5F3FD0"), hex_color("#8A5CFF"), hex_color("#C9B6FF")]
HAZARD = [hex_color("#4A0B10"), hex_color("#9C1E1E"), hex_color("#E04028"), hex_color("#FF6A3D"), hex_color("#FFB48C")]
SPARK = [hex_color("#5C3A00"), hex_color("#B07A00"), hex_color("#E8B400"), hex_color("#FFD84A"), hex_color("#FFF4BE")]
TOXIC = [hex_color("#08331F"), hex_color("#0F6B3A"), hex_color("#1BB35A"), hex_color("#3DFF7A"), hex_color("#C2FFD6")]
STEEL = [hex_color("#151224"), hex_color("#272140"), hex_color("#3D3560"), hex_color("#5D5488"), hex_color("#8F87B8")]

ALL = [INK, INK_2, INK_3, WHITE, TEXT, GREY, GREY_LIGHT, *CYAN, *MAGENTA, *VIOLET, *HAZARD, *SPARK, *TOXIC, *STEEL]
