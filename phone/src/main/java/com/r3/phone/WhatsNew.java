package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;

import com.r3.common.Loc;

/** Two lines about what changed, shown once after an update, and never on a fresh install. */
final class WhatsNew {

    private WhatsNew() {}

    /**
     * The note, on request. It used to open by itself on every update, on top of the keypad the
     * person was about to type on; now it is read from About, when he asks for it.
     */
    static void show(Activity a) {
        // A note must never be the reason a screen fails.
        try { showNow(a); } catch (Throwable ignored) {}
    }

    private static void showNow(Activity a) {
        SharedPreferences sp = T.sp(a);
        int now = BuildConfig.VERSION_CODE;
        int seen = sp.getInt("seenVc", 0);
        if (seen == 0) {
            // First run on this phone: the tour already explains the app, so nothing to announce.
            sp.edit().putInt("seenVc", now).apply();
            return;
        }
        if (seen >= now) return;
        sp.edit().putInt("seenVc", now).apply();
        String body = body(notesFor(now));
        if (body.isEmpty()) return;
        new AlertDialog.Builder(a)
                .setTitle(Loc.t("What's new") + "  ·  " + BuildConfig.VERSION_NAME)
                .setMessage(body)
                .setPositiveButton(Loc.t("OK"), null)
                .show();
    }

    /**
     * The note as one message: whatever lines this version has, joined with a blank line between.
     * A version with no lines, one line, or a missing entry all read correctly, and nothing is read
     * past the end of the array.
     */
    static String body(String[] lines) {
        if (lines == null) return "";
        StringBuilder b = new StringBuilder();
        for (String l : lines) {
            if (l == null || l.trim().isEmpty()) continue;
            if (b.length() > 0) b.append("\n\n");
            b.append(l);
        }
        return b.toString();
    }

    /** The two lines for a version, in the app's own language. Unknown versions say nothing. */
    /** For the tests: the lines a version carries, whatever their number. */
    static String[] notesForTest(int code) { return notesFor(code); }

    private static String[] notesFor(int code) {
        if (code == 81) {
            return new String[]{
                    Loc.t("The auto redial stops the moment you end the call yourself, from the red button on the screen or from the Stop on the notice: nothing dials again after that, and the notice goes with it.")};
        }
        if (code == 80) {
            return new String[]{
                    Loc.t("The SOS tile has its own siren now, so it is recognised without a name under it, and a press always answers: it says what it is doing, and it asks for the message permission or the contact when one of them is missing.")};
        }
        if (code == 79) {
            return new String[]{
                    Loc.t("One press in the emergency section, on the quiet notice, or on the SOS tile in the quick settings: the message goes to your emergency contact with your place and the time, the same one five presses of the volume key send."),
                    Loc.t("The words are yours now, in Settings under the emergency section: {location} and {time} are filled in by themselves, and if you delete them they are added at the end. WhatsApp cannot send for you, so the notice that says the message went carries a button that opens the chat with the words ready.")};
        }
        if (code == 78) {
            return new String[]{
                    Loc.t("A number is written the way you dial it: an Egyptian number shows as 01xxxxxxxxx, a foreign one keeps its plus and country code, and the plus stays in front even on an Arabic page."),
                    Loc.t("Copying a number gives digits only, ready to paste into WhatsApp or a message, and sharing one sends the same clean number.")};
        }
        if (code == 77) {
            return new String[]{
                    Loc.t("The band across the bottom where the tabs float takes every touch now, including the clear space beside the pill and around the round button: a thumb that lands there no longer opens the row underneath it."),
                    Loc.t("The lists keep clear of the whole band, so the last row stops above the tabs instead of running under them.")};
        }
        if (code == 76) {
            return new String[]{
                    Loc.t("Dragging the call log no longer stops under the finger: the picture the glass takes of the list used to be taken again on every frame of the drag, and it is now taken once, after the list settles."),
                    Loc.t("The gold shine on a VIP row also waits while the list is moving, and the time under each row is worked out once a minute instead of on every frame.")};
        }
        if (code == 75) {
            return new String[]{
                    Loc.t("The handset a call leaves in the status bar is a plain white shape now, so the system paints it with the notification's own red instead of leaving it white."),
                    Loc.t("The contacts page has its people from the last read the moment it opens, and a fresh install shows quiet grey rows instead of a loading line.")};
        }
        if (code == 74) {
            return new String[]{
                    Loc.t("The call log is on screen the moment the app opens: the last read of it is kept in a small file, so the rows are there in the first frame and «No calls» no longer appears while the phone is still being asked."),
                    Loc.t("The real read then corrects those rows quietly, in the background, without emptying the list or interrupting the keypad.")};
        }
        if (code == 73) {
            return new String[]{
                    Loc.t("The missed-call notice counts today only: it starts again at midnight, so a call from last night is not carried into this morning's count."),
                    Loc.t("Opening the log or calling the number back still takes the notice and the badge away.")};
        }
        if (code == 72) {
            return new String[]{
                    Loc.t("Opening the app no longer puts the update note in front of the keypad. The note is in About, on the Software row, whenever you want to read it."),
                    Loc.t("The system's opening screen wears the app's own green now instead of the system's colour, so the hand-over to the keypad no longer reads as something loading.")};
        }
        if (code == 71) {
            return new String[]{
                    Loc.t("A service that used to start itself before the app's first screen - and that nothing in the app used - is gone. The app now starts nothing at open except its own keypad."),
                    Loc.t("The download is a quarter of a megabyte smaller for the same app.")};
        }
        if (code == 70) {
            return new String[]{
                    Loc.t("The app opens on the keypad: the window no longer decodes the whole background picture before anything is drawn, and the call log, the address book and the reminders now load after the pad is already on screen."),
                    Loc.t("On the opening path the phone is asked for nothing until the first digit can be typed: the tone starts on the first key, and the update check and the opening chores follow the first frame.")};
        }
        if (code == 69) {
            return new String[]{
                    Loc.t("The missed-call handset is its own red drawing, kept apart from the app's icon, so nothing about the launcher's colour reaches it.")};
        }
        if (code == 68) {
            return new String[]{
                    Loc.t("The small handset a missed call leaves in the status bar is the app's own drawing now: a picture rather than a shape the system recolours, so it keeps its own form there."),
                    Loc.t("The entry in the shade is unchanged: the name and number, «Missed call» and the time, every call still waiting listed under it, and the count on the icon's badge.")};
        }
        if (code == 67) {
            return new String[]{
                    Loc.t("The note that appears once after an update can no longer stop the app from opening: it reads however many lines the version has, one or two."),
                    Loc.t("A missed call now leaves one entry in the shade with the name and number, «Missed call» and the time, and the calls still waiting are listed under it. The count rides on the icon's badge, and opening the log or calling back clears both."),
                    Loc.t("Everything from the last build is here too: saving a stranger from the call log's long-press menu, or from their page, asks whether it is a new contact or a number added to someone you already have.")};
        }
        if (code == 66) {
            return new String[]{
                    Loc.t("Saving a stranger from the long-press menu in the call log, or from their profile page, now asks the same question: a new contact, or the number added to someone you already have."),
                    Loc.t("The rest of that menu is untouched: a number you already have still opens its own edit page, and every other choice stays where it was.")};
        }
        if (code == 65) {
            return new String[]{
                    Loc.t("The WhatsApp button in the call log now shows on a number that is not in your contacts as well, so a stranger's call can be answered there too."),
                    Loc.t("Saving an unknown number asks which kind of save it is: a new contact, or the number added to someone already in your address book, found by searching.")};
        }
        if (code == 64) {
            return new String[]{
                    Loc.t("The picture behind the app is one cached layer now, and the glass under the keys is another, so a frame no longer blends two full screens of colour."),
                    Loc.t("Small phones: the pad's rows shrink to fit and the call button stays whole, and the line under a name drops the number instead of being chopped.")};
        }
        if (code == 63) {
            return new String[]{
                    Loc.t("The frame-timing line now starts with the screen's own rate, so a phone that says 120Hz can be told apart from one the app is holding at 60."),
                    Loc.t("It also times your finger: from the touch to the frame that answers it, average and worst.")};
        }
        if (code == 62) {
            return new String[]{
                    Loc.t("The frame-timing switch now shows its own numbers under the switch, in the same place it is turned on: average frame, worst frame, and how many frames took longer than 33ms."),
                    Loc.t("Turning the frame timing off stops it at once instead of leaving it watching in the background.")};
        }
        if (code == 61) {
            return new String[]{
                    Loc.t("Typing is lighter: the lists filter once your finger pauses instead of on every character, the suggestion row is left alone when it would show the same people, and the call log is no longer copied row by row."),
                    Loc.t("A background picture takes half the memory it did and the background page loads small thumbnails instead of nine full pictures. Settings also has a frame-timing switch that measures the app's own frames.")};
        }
        if (code == 60) {
            return new String[]{
                    Loc.t("Eight photographs live in the app now: open Settings, then Background, and tap the one you want behind the call screen. A picture of your own comes from the gallery, and the app never asks for permission on your pictures."),
                    Loc.t("Words that were hard to read are fixed: the chosen filter and the default-app banner on the black look, and the quiet line under a name in every look, all read above 4.5:1 now.")};
        }
        if (code == 59) {
            return new String[]{
                    Loc.t("The call screen carries WhatsApp where Message was, drawn like the rest of the call's buttons: one tap opens the chat with the person you are talking to."),
                    Loc.t("The call log says what each call is at a glance: a scheduled call wears an amber clock and its day, a missed call stays red, and someone you call every day carries a small repeat mark beside the name.")};
        }
        if (code == 58) {
            return new String[]{
                    Loc.t("Every mark that sits on the picture has its own disc now, a white one in the light looks and the app's dark card in the dark ones, so the open row's actions and the info button read on any wallpaper."),
                    Loc.t("A scheduled call asks for the day and then the time, keeps the day in front of you while you set the hour, and never books tomorrow without telling you.")};
        }
        if (code == 57) {
            return new String[]{
                    Loc.t("An incoming call reads again in the light looks: the name and the line under it are white on the card, and the answer and decline marks are white on their circles."),
                    Loc.t("The answer circle wears the app icon's own green, and the floating buttons are a small card now instead of a dark block over the screen.")};
        }
        if (code == 56) {
            return new String[]{
                    Loc.t("The number you select in the dial field now shows as selected: a sage wash over the digits, in every look."),
                    Loc.t("The minutes counter beside the star shows from the first second you talk today, and says the seconds until a whole minute is reached.")};
        }
        if (code == 55) {
            return new String[]{
                    Loc.t("The pad's own surface reaches the bottom of the screen now, under the navigation bar, with no strip of the picture left under it."),
                    Loc.t("With the pad away the picture fills the whole screen: no edge of the pad and no digit is left at the bottom, and the pill floats on the picture.")};
        }
        if (code == 54) {
            return new String[]{
                    Loc.t("Your own picture is behind the app again in every look: the light looks keep a light wash over it and the dark looks a dark one, so every word stays readable."),
                    Loc.t("The blur slider starts at zero now, so the picture is exactly as it is; move it if you want it softer.")};
        }
        if (code == 53) {
            return new String[]{
                    Loc.t("A VIP row's gold edge now sits on the row's own edge, with no colour left under it, and a missed row's red does the same."),
                    Loc.t("The gold shine is back and travels round that edge, the same weight all the way round.")};
        }
        if (code == 52) {
            return new String[]{
                    Loc.t("A VIP row carries a slow gold shine round its edge, and the colour of a VIP or a missed row closes on all four sides."),
                    Loc.t("Recents: the dates have their own line with Any day first, and the call filters fill the line.")};
        }
        if (code == 51) {
            return new String[]{
                    Loc.t("Glass look: a VIP call and a missed call wear their colour on the row again, not only on the name."),
                    Loc.t("Contact cleanup: Smart select ticks every duplicate and leaves one name in each group. Deleting stays your press.")};
        }
        if (code == 50) {
            return new String[]{
                    Loc.t("My card: your name, your number, a photo and a cover, and any other numbers or links you want on it."),
                    Loc.t("The square is made from everything you write, and it changes the moment you change a field. Save the card to your contacts or as a picture.")};
        }
        if (code == 49) {
            return new String[]{
                    Loc.t("The calls list scrolls the way it did before: the refresh no longer waits and no longer rebuilds behind your finger."),
                    Loc.t("This build keeps a lighter record of the list, so a stop in the scroll can still be found without the record itself slowing it down.")};
        }
        if (code == 48) {
            return new String[]{
                    Loc.t("The calls list no longer rebuilds itself under your finger: a refresh that arrives while you scroll waits for the list to settle."),
                    Loc.t("This build also keeps a frame-by-frame record of the list, so if a stop is still there it says which line caused it.")};
        }
        if (code == 47) {
            return new String[]{
                    Loc.t("The contacts list now stops above the tab bar, so the last name is never hidden behind it."),
                    Loc.t("This build records what the calls list does while you drag it, so a stop in the scroll can be found and fixed.")};
        }
        if (code == 46) {
            return new String[]{
                    Loc.t("Words that had gone white on a white page are readable again, in every theme: the settings rows, the supporters page, About and the private password box."),
                    Loc.t("The calls list no longer stops under your finger while you scroll, and the app icon is one flat green in every look.")};
        }
        if (code == 45) {
            return new String[]{
                    Loc.t("The round button beside the tabs now hides the keypad and brings it back, the way the pull does."),
                    Loc.t("The tab bar is drawn above every page, so the way back to the tabs is never covered, and the contacts list stops above it.")};
        }
        if (code == 44) {
            return new String[]{
                    Loc.t("Every call row says which line it used, and the incoming-call card is filled solid so nothing behind it reads through the name."),
                    Loc.t("The call filters keep their full words on any screen width, and the date row beside them gets its own room.")};
        }
        if (code == 43) {
            return new String[]{
                    Loc.t("Search finds exactly what you type: a name with a number in it is still a name, and only digits search the numbers."),
                    Loc.t("The call filters show their full labels in English, and a search with no match says so.")};
        }
        if (code == 42) {
            return new String[]{
                    Loc.t("The call filters stay where they are at the top of the list, so the filter in use is always on screen."),
                    Loc.t("The date row scrolls on its own to the date you picked.")};
        }
        if (code == 41) {
            return new String[]{
                    Loc.t("Pulling the keypad sheet away no longer moves the calls list: only the sheet moves, and the list stays exactly where it was."),
                    Loc.t("The call filters and the dates now sit in one compact row, so more of the list shows above the keypad.")};
        }
        if (code == 40) {
            return new String[]{
                    Loc.t("The keypad sheet now leaves the page the moment your finger moves, and the tab bar keeps its place under it."),
                    Loc.t("Scrolling is quicker: the list follows the finger straight away and the fling carries further.")};
        }
        if (code == 39) {
            return new String[]{
                    Loc.t("The end of a call is cleaner: only our own line under the number, with nothing extra from the system."),
                    Loc.t("Fixes from your testing, so the app reads the same in Arabic in both looks.")};
        }
        if (code == 38) {
            return new String[]{
                    Loc.t("Settings is a short list of categories now: each row opens its own page, so nothing is buried in one long page."),
                    Loc.t("In the glass look the app opens on the keypad, the calls list above the pad scrolls, and a small VIP mark sits on the contact photo.")};
        }
        if (code == 37) {
            return new String[]{
                    Loc.t("The keypad and the bar under it are one surface now: same colour, same frost, no strip between them, and the digits sit far apart the way your photo does."),
                    Loc.t("A number on the private list stays private on the call screen too - no name, no photo, no number - and the caller photo is bright again instead of sitting under a black wash.")};
        }
        if (code == 36) {
            return new String[]{
                    Loc.t("The calm look has its own colours again: the private list, the settings rows and the small icons are sage and gold, with no bright blue anywhere."),
                    Loc.t("Every number on the private list says what the log does with it, the arrows point the right way in Arabic and English, and the contact page no longer says you talked this month when you did not.")};
        }
        if (code == 35) {
            return new String[]{
                    Loc.t("The label under the green call button on the contact page was white on white; it is dark now like every other label there, and the small screens in the answer-style choice follow the same rule."),
                    Loc.t("The private list has a way in you can see: a row to add a number, a menu on every number, and a double tap or a long press on the word Phone.")};
        }
        if (code == 34) {
            return new String[]{
                    Loc.t("The two rows at the bottom of the private list carry their own marks now: a padlock for locking it, and a key for changing the password."),
                    Loc.t("Every amount on the supporters page sits on a dark chip with a gold edge, so it reads on the light rows too.")};
        }
        if (code == 33) {
            return new String[]{
                    Loc.t("A double tap on the word Phone opens a private list: any number on it shows in the log as Private Number, with no name, no number and no photo."),
                    Loc.t("The list sits behind a password of 4 to 6 digits, kept scrambled on the phone, and it locks itself two minutes after the last look. While it is open the log shows the real names again.")};
        }
        if (code == 32) {
            return new String[]{
                    Loc.t("On the supporters page the names are light and readable, every amount is one clear colour, and the back arrow sits at the top of the page like every other screen."),
                    Loc.t("The glass look has real depth now: the wallpaper is frosted behind the cards, and Missed, Incoming and Outgoing are dark on a light strip instead of sinking into it.")};
        }
        if (code == 31) {
            return new String[]{
                    Loc.t("WhatsApp opens from an open row again: Android 11 and later hid the app from us, so the tap did nothing even with WhatsApp installed."),
                    Loc.t("The number goes out in its full international form, and WhatsApp Business works too.")};
        }
        if (code == 30) {
            return new String[]{
                    Loc.t("WhatsApp in an open row now hands the number over in its full international form, so WhatsApp finds the account instead of saying it has none."),
                    Loc.t("It opens the chat inside WhatsApp itself, and it works for a number written with or without the leading zero.")};
        }
        if (code == 29) {
            return new String[]{
                    Loc.t("The call log is split into days: today, yesterday, then the weekday with its date, and the heading of the day stays at the top while you scroll through it."),
                    Loc.t("Every word on the light page is dark and readable now, in the settings and the contact page too, and an off switch is grey instead of blue.")};
        }
        if (code == 28) {
            return new String[]{
                    Loc.t("The gold VIP row and the red missed row: everything written inside them is dark and clear now, on every look."),
                    Loc.t("On the glass page the name and the number used to sink into the light card behind them.")};
        }
        if (code == 27) {
            return new String[]{
                    Loc.t("Tap any row in the call log and it opens: how many times you spoke and when you last did, with Share, Copy number, Message, Call and WhatsApp under it."),
                    Loc.t("Another row closes it, and a second tap on the same row closes it too.")};
        }
        if (code == 26) {
            return new String[]{
                    Loc.t("Mark someone as VIP from their page: their whole row turns gold in the call log and in the contacts list, and their name is gold on the call screen."),
                    Loc.t("A VIP with a photo keeps the photo; without one, their letter sits in a gold coin. The mark stays on your phone with the rest of your settings.")};
        }
        if (code == 25) {
            return new String[]{
                    Loc.t("Choosing anything in the settings no longer throws the page back to the top: the page stays exactly where you were."),
                    Loc.t("This covers every choice in the page, the appearance and the style ones too.")};
        }
        if (code == 24) {
            return new String[]{
                    Loc.t("The settings are tidied into seven sections now: calls, appearance, nuisance calls, privacy and security, emergency, backup and tools, and one small section about the app at the bottom."),
                    Loc.t("Nothing was taken away: every setting that existed still exists, it is only in the place it belongs.")};
        }
        if (code == 23) {
            return new String[]{
                    Loc.t("While you slide to answer, the whole screen tells you where the finger is going: green when it will answer, red when it will decline, so you know before you let go."),
                    Loc.t("The answer style itself is in Appearance, with both ways drawn as small screens.")};
        }
        if (code == 22) {
            return new String[]{
                    Loc.t("Answering a call is your choice now: two round buttons, or one pill you slide right to answer and left to decline. Both are drawn as small screens in Appearance, so you pick by looking."),
                    Loc.t("You will find it in Appearance, on the answer style row.")};
        }
        if (code == 21) {
            return new String[]{
                    Loc.t("The app's icon is yours to pick now: three faces, each drawn the way the home screen will show it, and nothing changes until you press «تم»."),
                    Loc.t("You will find them in Appearance, on the app icon row.")};
        }
        if (code == 20) {
            return new String[]{
                    Loc.t("Your own card with a square another phone can scan, a cleanup for duplicate names, and an offer to save a number you just spoke to for the first time."),
                    Loc.t("The Egyptian emergency numbers in one place, with a message that sends your place, the minutes you talked this month, and a fingerprint lock for the whole app.")};
        }
        if (code == 19) {
            return new String[]{
                    Loc.t("A sheet after every call, off until you turn it on, keeps a note on the number and can remind you in an hour, tomorrow morning or in a week. A small badge at the top shows the minutes you talked today."),
                    Loc.t("The call goes to the car kit by itself and comes back to your ear when you lift the phone. «Keep in touch» reminds you to call the people you choose, and five presses of a volume key send your place to one contact.")};
        }
        if (code == 18) {
            return new String[]{
                    Loc.t("A code that arrives by text comes up with a copy button, private numbers hide behind a secret, and an unknown number shows its network, its governorate and how often it called."),
                    Loc.t("Block a whole prefix at once, see the call statistics, book a call for a time you choose, and search the log in plain words.")};
        }
        if (code == 17) {
            return new String[]{
                    Loc.t("A missed call comes back as a reminder after a quarter of an hour if nobody was called back. Change the wait or turn it off in Settings."),
                    Loc.t("Export the names on the phone and the whole call log to one Excel file, and give any person their own ringtone from the number's menu.")};
        }
        if (code == 16) {
            return new String[]{
                    Loc.t("Blocking: block a number from the log or from the settings, and silence unknown numbers that keep calling. Both stay off until you turn them on."),
                    Loc.t("Backup: save your settings to a file and restore them on a new phone, and «Something went wrong?» sends the last error with the version and the phone model.")};
        }
        return null;
    }
}
