package pl.bzzz.app.data

import java.time.LocalDate

data class Fact(val title: String, val text: String, val tag: String)

/** Ciekawostki o pszczołach i pszczelarstwie. */
object Facts {

    val all: List<Fact> = listOf(
        Fact("Krótkie lato, długa zima", "Robotnica wylęgła w sezonie żyje zwykle 5–6 tygodni. Pszczoły zimowe, wychowane późnym latem, potrafią przeżyć kilka miesięcy – aż do wiosny.", "Biologia"),
        Fact("Królowa składania jaj", "W szczycie sezonu matka może złożyć nawet ok. 2000 jaj na dobę – więcej, niż sama waży.", "Biologia"),
        Fact("16 – 21 – 24", "Tyle dni trwa rozwój od jaja do dorosłego owada: matki 16, robotnicy 21, a trutnia 24 dni.", "Biologia"),
        Fact("Truteń bez żądła", "Trutnie nie mają żądła i nie zbierają pokarmu. Ich zadaniem jest unasiennienie młodych matek z innych rodzin.", "Biologia"),
        Fact("Odkrycie z Dolnego Śląska", "To, że trutnie rozwijają się z niezapłodnionych jaj (partenogeneza), opisał w XIX wieku śląski pszczelarz ks. Jan Dzierżon.", "Historia"),
        Fact("Taniec, który dał Nobla", "Zbieraczki przekazują położenie pożytku tańcem werbunkowym. Za odczytanie tego „języka” Karl von Frisch otrzymał w 1973 r. Nagrodę Nobla.", "Nauka"),
        Fact("Pięć oczu", "Pszczoła ma dwoje oczu złożonych i trzy przyoczka na czubku głowy, które pomagają w orientacji według światła.", "Biologia"),
        Fact("Świat w ultrafiolecie", "Pszczoły widzą ultrafiolet, ale nie odróżniają czerwieni. Wiele kwiatów ma niewidoczne dla nas wzory UV, które prowadzą owady do nektaru.", "Nauka"),
        Fact("Własny inkubator", "W gnieździe z czerwiem pszczoły utrzymują ok. 34–35 °C – niezależnie od pogody na zewnątrz.", "Biologia"),
        Fact("Ogrzewanie drżeniem", "Zimą pszczoły tworzą kłąb i ogrzewają go, drżąc mięśniami skrzydłowymi bez poruszania skrzydłami. Nie ogrzewają ula, tylko siebie nawzajem.", "Biologia"),
        Fact("Geniusz sześciokąta", "Sześciokątne komórki pozwalają zbudować plaster o największej pojemności przy najmniejszym zużyciu wosku.", "Nauka"),
        Fact("Wosk z odwłoka", "Wosk wydzielają gruczoły woskowe na spodzie odwłoka młodych robotnic – w postaci cieniutkich łuseczek.", "Biologia"),
        Fact("Mniej wody, dłuższa trwałość", "Większość miodów może zawierać najwyżej 20% wody (wrzosowy – 23%). Niska wilgotność i kwaśny odczyn sprawiają, że miód jest bardzo trwały.", "Miód"),
        Fact("Krystalizacja to dobra wiadomość", "Krystalizacja jest naturalna. Miód rzepakowy krystalizuje już po kilku dniach–tygodniach, akacjowy – bardzo powoli.", "Miód"),
        Fact("Miód nie tylko z kwiatów", "Miód spadziowy powstaje ze spadzi – słodkiej wydzieliny mszyc i czerwców żerujących na drzewach iglastych i liściastych.", "Miód"),
        Fact("Polskie miody pod ochroną UE", "Unijną ochronę nazwy mają m.in.: miód wrzosowy z Borów Dolnośląskich, podkarpacki miód spadziowy, miód spadziowy z Beskidu Wyspowego, miód drahimski i miód kurpiowski.", "Miód"),
        Fact("Trójniak, dwójniak, półtorak", "Nazwy miodów pitnych pochodzą od proporcji miodu do wody. Polskie miody pitne mają w UE status Gwarantowanej Tradycyjnej Specjalności.", "Tradycja"),
        Fact("Obnóża", "Pyłek – główne źródło białka – pszczoły przynoszą w „koszyczkach” na tylnych nogach jako kolorowe grudki zwane obnóżami.", "Biologia"),
        Fact("Kit na wszystko", "Propolis służy do uszczelniania ula. Pszczoły „balsamują” nim też intruzów zbyt dużych, by wynieść je z ula, np. martwą mysz.", "Biologia"),
        Fact("Pokarm królewski", "Mleczko pszczele wytwarzają gruczoły gardzielowe młodych robotnic. Larwa przyszłej matki jest nim karmiona przez cały rozwój.", "Biologia"),
        Fact("Zapas na całe życie", "Podczas lotów godowych matka łączy się z kilkunastoma trutniami i gromadzi nasienie wystarczające na kilka lat czerwienia.", "Biologia"),
        Fact("Rójka", "Rójka to naturalny sposób rozmnażania rodzin: stara matka wylatuje z częścią pszczół, a w ulu wygryza się nowa.", "Biologia"),
        Fact("Kariera od środka", "Młoda robotnica najpierw czyści komórki, karmi larwy, buduje plastry i pilnuje wylotka. Po ok. trzech tygodniach zostaje zbieraczką.", "Biologia"),
        Fact("Klimatyzacja", "W upał pszczoły przynoszą wodę i wachlują skrzydłami przy wylotku – parowanie chłodzi gniazdo, a przy okazji odparowuje wodę z nektaru.", "Biologia"),
        Fact("Strażniczki i zapach", "Strażniczki przy wylotku rozpoznają współlokatorki po zapachu. Obce pszczoły, zwłaszcza rabusie, są zatrzymywane.", "Biologia"),
        Fact("Substancja mateczna", "Feromony matki utrzymują spójność rodziny i hamują rozwój jajników robotnic. Gdy matki brak, rodzina zauważa to w ciągu kilku godzin.", "Biologia"),
        Fact("Żądło z zadziorami", "Żądło robotnicy ma zadziory – po użądleniu ssaka zostaje w skórze i pszczoła ginie. Matka ma gładkie żądło i może żądlić wielokrotnie.", "Biologia"),
        Fact("Pszczele uczenie się", "Pszczoły szybko uczą się kojarzyć zapach z nagrodą – w laboratoriach wykorzystuje się to w badaniach pamięci i uczenia.", "Nauka"),
        Fact("Prędkość lotu", "Pszczoła lata z prędkością ok. 25 km/h, a jej skrzydła wykonują ponad 200 uderzeń na sekundę – stąd charakterystyczne „bzzz”.", "Biologia"),
        Fact("Zasięg lotów", "Zbieraczki latają zwykle do 2–3 km od ula, a przy braku pożytku – kilka kilometrów dalej.", "Biologia"),
        Fact("Pierwszy ul ramowy", "Ul z ruchomymi ramkami jako pierwszy skonstruował Piotr Prokopowicz (1814). Kilkadziesiąt lat później Lorenzo Langstroth opisał „odstęp pszczeli”.", "Historia"),
        Fact("Odstęp pszczeli", "Szczeliny ok. 6–9 mm pszczoły zostawiają wolne – mniejsze zakitowują, większe zabudowują. Na tej zasadzie działa każdy nowoczesny ul.", "Pszczelarstwo"),
        Fact("Bartnictwo w UNESCO", "W 2020 r. bartnictwo – dawne pszczelarstwo w dziuplach drzew – wpisano na listę niematerialnego dziedzictwa UNESCO (wniosek Polski i Białorusi).", "Tradycja"),
        Fact("20 maja", "Światowy Dzień Pszczół ustanowiła ONZ z inicjatywy Słowenii. Data to rocznica urodzin Antona Janšy, pioniera nowoczesnego pszczelarstwa.", "Tradycja"),
        Fact("Nasza rodzima pszczoła", "Pszczoła środkowoeuropejska (Apis mellifera mellifera) to rasa rodzima dla Polski. Jej lokalne linie, np. augustowska i kampinoska, objęte są programem ochrony zasobów genetycznych.", "Pszczelarstwo"),
        Fact("Popularne ule w Polsce", "W polskich pasiekach najczęściej spotyka się ule wielkopolskie, Dadant i warszawskie poszerzane – różnią się wymiarem ramki.", "Pszczelarstwo"),
        Fact("Zapylanie to plon", "Obecność pszczół na plantacji rzepaku może zwiększyć plon nawet o ok. 30%. Pszczoły zapylają też sady, truskawki i gryki.", "Rolnictwo"),
        Fact("Skąd przybyła warroza", "Pierwotnym żywicielem dręcza pszczelego jest pszczoła wschodnia (Apis cerana). Po przejściu na pszczołę miodną roztocz rozprzestrzenił się po świecie, w Polsce – w latach 80. XX wieku.", "Choroby"),
        Fact("Kula ciepła", "Pszczoły wschodnie, a w pewnym stopniu także nasze, potrafią zabić szerszenia, oblepiając go kulą i podnosząc temperaturę ponad jego próg przeżycia.", "Nauka"),
        Fact("Wole miodowe", "Zbieraczka przenosi nektar w wolu miodowym – jednorazowo kilkadziesiąt miligramów. Na 1 kg miodu potrzeba wielu tysięcy lotów.", "Miód"),
        Fact("Pszczoły liczą", "W badaniach pszczoły potrafiły odróżniać niewielkie liczby elementów i uczyć się pojęć „więcej” i „mniej”.", "Nauka"),
        Fact("Czyszczący oblot", "Pszczoły nie wypróżniają się w ulu. Zimą czekają na ciepły dzień na oblot oczyszczający – plamy na śniegu przed ulem to dobry znak.", "Pszczelarstwo")
    )

    fun ofTheDay(date: LocalDate = LocalDate.now()): Int = (date.dayOfYear + date.year) % all.size
}
