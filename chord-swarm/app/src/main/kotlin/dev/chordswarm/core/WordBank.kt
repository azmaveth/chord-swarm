package dev.chordswarm.core

/** Common English, plus words that come up when talking to agents about code. */
object WordBank {
    val words: List<String> = """
        the he she tee eh tenth teeth thee ethene
        in an at it eat ate tea ten net tie tin tan ant hat hit hint than that then thin neat heat nine inn hen tint tent taint
        antenna attain intent innate initiate heathen
        as is so on or to not no her his has are was one our its other into some more than these those rest test tests
        so sort store story start state stats east west north south near far after area rate ratio ration
        noon soon root roots hoot shoot shot short shirt shore share shear sheet sheets shine shines
        note notes tone stone stones store stores restore ore core error errors terror mirror
        reason season senator train trains rain rains raise raised arise area arena art arts heart hearts earth
        tree trees three thirteen threat throne throat thorn this thesis theater
        hero heroes horse horses house host hosts horror hire hired
        sit sits site sites set sets seat seats see seen sea seas sent sense tense tennis
        ear ears earn hear hears heart rather either neither other another others
        ten tens net nets nest nests nose noses inner insert inserts insist resist
        toast roast roaster toaster rooster roster star stars stir tire tires tear tears
        cat car card care case cash catch chat chart cheat cheer chain chair choice choose close code codes
        could count country course court cause cute cut cuts circuit cache cached cookie
        do does did done down day days data date dates debate deed deep deer desert desk detail diet
        due during dust duty dead dear death decide decision direct director document dozen drain
        under undo unit unite united until upon use used user users usual audio sound sounds
        round around ground hundred thunder include included reduce produce product
        and hand hands hard head heard hello help here hidden hide high hill
        code coder decode encode docs read reads ready red rode road reader thread threads
        file files fill film filter final find fine finish fire first five fix flag flat flow follow food foot for force
        form found four free fresh friend from front full fun function
        like line lines link list listen little live local lock log logs long look lose loss lost lot love low lower
        all also always already alone allow allowed later last late launch learn least leave left let letter level
        while white who whole why wide wife will wild win wind window winter wish with without woman wonder wood word words work
        world worry would write writer wrong wall want warm wash watch water wave way we weak wear week well what wheel when where which
        life leaf self shelf half wolf flower follow fellow
        game gave get gets girl give given glad glass go goes going gold good got great green grow guess guide
        make man many map mark may maybe me mean meet member memory merge message method middle might mind minute miss mode
        model moment money month moon morning most mother mouse move movie much music must my
        year yes yet you young your yellow yesterday yard type try trying
        agent agents image images angry again against age ago magic major manage manager
        back bad bag ball bank base bath be bear beat beauty because become bed been before begin behind believe below best
        better between big bird bit black blood blue board boat body book both bottom box boy branch brave bread break bring
        brother brown bug bugs build builds built burn bus busy but buy by
        page paint pair paper parent park part party pass past path pay peace people perhaps person phone photo pick picture
        piece place plan plane plant play please plus point poor pop possible post power prefer present press pretty price
        private probably problem process program prompt prompts proof public pull push put
        very view visit voice vote value values valid version video village over even ever every never seven several save saved
        serve server service solve
        job jobs join joke judge juice jump just jail jacket adjust object project reject subject
        key keys kick kid kind king kitchen knee knife know known ask asks bike break desk drink lake market milk quick
        skill skin sky speak spoke stick strike take taken talk task tasks thank think token tokens walk wake week weekend
        expect expert explain extra exact example excuse exist exit mix next six sixty text texts index context
        question quiet quit quite queue quick query queries request require equal quote quality quarter unique
        zero zoo zone size sizes prize puzzle lazy crazy frozen freeze amaze quiz organize realize
        apple answer animal air afraid address add
        change child children city class clean clear climb clock cloud cold color come common company compare compile complete
        computer config consider contain continue control cook cool copy corner cost cover create cross cry current
        dance dark daughter debug decide deploy describe design device different difficult dinner discover dog door double
        draw dream dress drive drop dry
        easy edge edit eight else email empty end enemy energy engine enjoy enough enter evening event everyone everything
        exercise eye eyes
        face fact fail failed fall family famous fast father fear feel felt few field fight finger fingers fly forest
        forget forward future
        garden gate gather general gentle gift git happen happy heavy hold hole home hope hot hour huge human hungry hurry
        idea imagine important improve inside instead interest island issue issues itself
        keyboard language large laugh lead leg less lesson light lamp moth moths night
        machine math matter measure metal million modern mountain mouth
        name nature need neighbor new news nice nobody nothing notice number
        ocean offer office often oil old once only open opinion option options order orange output
        pattern pencil perfect piano plain planet pleasure pocket police position practice prepare
        quickly rabbit race radio rare reach real receive record refactor remember remove repeat reply report repo result
        return review rich ride right ring rise river rock role roll room rule rules run running
        safe salt same sand school screen script search second secret seem sell send sentence separate serious seven shall
        shape sharp shell ship shop should shout show shower shut sick side sign silent silver simple since sing sister
        sleep slow small smart smell smile smooth snow soft soldier solution song space special speed spell spend spring
        square stage stand station stay step still stop store storm strange stream street string strong student study stupid
        such sudden sugar suggest summary summer sun support sure surface surprise sweet swim switch system
        table tail tall teach team tell terminal thing things thousand through throw thumb ticket time tiny today together
        tomorrow tonight tool tools top total touch toward town toy track travel trick trip trouble truck true trust truth
        turn twelve twenty twice two
        update upgrade upload upper useful
        wait warning weather wrote variable yourself zoom twiddler chord chords swarm
    """.trim().split(Regex("\\s+")).distinct()
}
