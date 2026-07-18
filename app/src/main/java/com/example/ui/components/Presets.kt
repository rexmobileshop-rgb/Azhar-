package com.example.ui.components

data class SinhalaPreset(
    val title: String,
    val styleLabel: String,
    val text: String,
    val description: String
)

object SinhalaPresets {
    val list = listOf(
        SinhalaPreset(
            title = "සුභපැතුම (Greetings)",
            styleLabel = "Conversational",
            text = "හලෝ, කොහොමද ඔයාට? අද දවස ඔයාට ඉතාමත් සුභ දවසක් වෙන්න කියලා මම හදවතින්ම ප්‍රාර්ථනා කරනවා. අපේ මේ අලුත් සිංහල කටහඬ තාක්ෂණය ගැන ඔයා මොකද හිතන්නේ? මේක ඇත්තටම නියමයි නේද!",
            description = "A warm, personal greeting. Great for social messages."
        ),
        SinhalaPreset(
            title = "හැඳින්වීම (Introduction)",
            styleLabel = "Friendly & Warm",
            text = "ආයුබෝවන්! සිංහල වොයිස් ඒ.අයි. වෙත ඔබව ඉතාමත් සාදරයෙන් පිළිගනිමු. ඔබගේ ඕනෑම ලිඛිත සටහනක් ඉතාමත් පැහැදිලි, ස්වභාවික සිංහල කටහඬක් බවට පත් කිරීමට අපට පුළුවන්. අදම මෙය අත්හදා බලන්න.",
            description = "Welcoming presentation intro. Ideal for guides & explainers."
        ),
        SinhalaPreset(
            title = "ප්‍රවර්ධනය (Promo Hook)",
            styleLabel = "Energetic & Fun",
            text = "හෙලෝ යාළුවනේ! ඔන්න අද අපි අරගෙන ආවා සුපිරිම වීඩියෝ එකක්. වීඩියෝ එකට ලයික් එකක් දාලා, තාම අපේ චැනල් එක සබ්ස්ක්‍රයිබ් කරලා නැත්නම් දැන්ම සබ්ස්ක්‍රයිබ් කරන්න. යාළුවන්ටත් ශෙයා කරන්න අමතක කරන්න එපා!",
            description = "High-energy social media hook. Perfect for YouTube/TikTok."
        ),
        SinhalaPreset(
            title = "කතන්දරය (Narrative)",
            styleLabel = "Storytelling",
            text = "එක්තරා ලස්සන පුංචි ගමක, මහ වනාන්තරයකට මායිම්ව කුඩා ගල් නිවසක් තිබුණා. එහි වාසය කළේ ඉතාමත් කාරුණික මහලු සීයා කෙනෙක්. එදා රෑ මුළු අහස පුරාම කළු වලාකුළු පිරිලා තිබුණා. සීතල හුළඟක් හමා ගියා...",
            description = "Dramatic pacing. Ideal for traditional audiobooks & stories."
        )
    )
}
