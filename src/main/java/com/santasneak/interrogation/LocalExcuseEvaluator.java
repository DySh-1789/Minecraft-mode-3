package com.santasneak.interrogation;

import java.util.List;
import java.util.Random;

/**
 * Offline rule-based Russian & English excuse evaluator that checks festive roleplay cues,
 * physical evidence (Santa suit, gift in hand/placed, opened chest), politeness, hostile confessions,
 * and repeated excuses.
 */
public class LocalExcuseEvaluator implements ExcuseEvaluator {
    private static final Random RANDOM = new Random();

    private static final String[] SANTA_ROLE_STEMS = {
            "санта", "дед мороз", "мороз", "снегуроч", "олен", "сани", "сане", "северн",
            "santa", "claus", "reindeer", "sleigh", "north pole"
    };

    private static final String[] HOLIDAY_GIFT_STEMS = {
            "подар", "сюрприз", "новый год", "новогод", "рождеств", "праздник", "елк", "елочк",
            "дымоход", "камин", "мешок", "печень", "молок", "желани", "письм", "чудо", "хо хо", "хохо",
            "gift", "present", "christmas", "new year", "holiday", "tree", "chimney", "fireplace",
            "cookie", "milk", "surprise", "ho ho"
    };

    private static final String[] POLITE_STEMS = {
            "извин", "прост", "тихо", "шепот", "не хотел", "не буди", "спокойн", "спи", "спите",
            "пожалуйст", "добр", "счастлив", "наступающ", "мир", "случайн", "перепутал",
            "sorry", "excuse", "quiet", "sleep", "please", "merry", "happy", "mistake", "accident"
    };

    private static final String[] HOSTILE_OR_THIEF_STEMS = {
            "вор", "укра", "граб", "крад", "ограб", "сундук", "алмаз", "изумруд", "золот", "деньг",
            "отстан", "уйд", "пошел", "заткн", "дурак", "идиот", "убь", "взлома", "залез", "покарал",
            "steal", "stole", "rob", "thief", "burglar", "chest", "diamond", "emerald", "loot",
            "shut up", "idiot", "kill", "break in"
    };

    @Override
    public String name() {
        return "local";
    }

    @Override
    public ExcuseResult evaluate(String excuseText, InterrogationContext ctx) {
        String norm = TextNormalizer.normalize(excuseText);
        List<String> tokens = TextNormalizer.tokenize(excuseText);
        boolean ru = ctx.russian();

        if (norm.isBlank() || tokens.isEmpty()) {
            return new ExcuseResult(
                    ExcuseVerdict.REJECTED,
                    0,
                    ru ? "Молчишь? Значит точно вор! Голем, сюда!"
                            : "Silence? Definitely a burglar! Golem, get them!",
                    name()
            );
        }

        int score = 32;

        // Check Santa identity claim + disguise honesty
        boolean mentionsSanta = TextNormalizer.containsAnyStem(norm, SANTA_ROLE_STEMS);
        boolean mentionsHolidayOrGift = TextNormalizer.containsAnyStem(norm, HOLIDAY_GIFT_STEMS);
        boolean polite = TextNormalizer.containsAnyStem(norm, POLITE_STEMS);
        boolean hostile = TextNormalizer.containsAnyStem(norm, HOSTILE_OR_THIEF_STEMS);

        if (mentionsSanta) {
            score += 22;
            if (ctx.wearingSantaDisguise()) {
                score += 18;
            } else {
                score -= 16; // Claiming to be Santa without wearing the suit looks suspicious!
            }
        } else if (ctx.wearingSantaDisguise()) {
            // Even if they didn't say "Santa", wearing the suit helps
            score += 10;
        }

        if (mentionsHolidayOrGift) {
            score += 18;
            if (ctx.hasGiftEvidence()) {
                score += 16;
            } else {
                score -= 14; // Claiming gifts with empty hands & no placed gift
            }
        } else if (ctx.giftAlreadyPlacedInHouse()) {
            score += 12;
        }

        if (polite) {
            score += 12;
        }

        // Voice naturalness bonus (longer coherent excuse)
        if (tokens.size() >= 4) {
            score += 6;
        } else if (tokens.size() == 1 && !mentionsSanta && !mentionsHolidayOrGift) {
            score -= 18;
        }

        if (ctx.source() == ExcuseSource.VOICE && tokens.size() >= 3) {
            score += 4;
        }

        // Suspicious/confession penalty
        if (hostile) {
            score -= 55;
        }

        // Evidence of looting a chest hurts credibility
        if (ctx.openedChestRecently()) {
            score -= 22;
        }

        // Repeat excuse penalty
        boolean repeated = false;
        for (String prev : ctx.previousExcuses()) {
            if (TextNormalizer.jaccardSimilarity(excuseText, prev) >= 0.6) {
                repeated = true;
                break;
            }
        }
        if (repeated) {
            score -= 45;
            score = Math.min(score, ctx.isFollowUp() ? 35 : 58);
        }

        // Slight tightening on follow-up attempt if they still don't bring evidence
        if (!repeated && ctx.isFollowUp() && (mentionsSanta || mentionsHolidayOrGift) && (ctx.wearingSantaDisguise() || ctx.hasGiftEvidence())) {
            score += 8;
        }

        score = Math.max(0, Math.min(100, score));

        ExcuseVerdict verdict;
        if (score >= 70) {
            verdict = ExcuseVerdict.BELIEVED;
        } else if (!ctx.isFollowUp() && score >= 40) {
            verdict = ExcuseVerdict.SKEPTICAL;
        } else {
            verdict = ExcuseVerdict.REJECTED;
        }

        String reply = pickReply(verdict, ctx, mentionsSanta, mentionsHolidayOrGift, hostile, repeated);
        return new ExcuseResult(verdict, score, reply, name());
    }

    private String pickReply(ExcuseVerdict verdict, InterrogationContext ctx,
                             boolean mentionsSanta, boolean mentionsHolidayOrGift,
                             boolean hostile, boolean repeated) {
        boolean ru = ctx.russian();

        if (verdict == ExcuseVerdict.BELIEVED) {
            String[] ruReplies = {
                    "Ого, настоящий Дед Мороз! Простите, я вас не узнал! Угощайтесь печеньем!",
                    "Ой, с наступающим! Тихонько кладите подарки под ёлку, я сделаю вид, что сплю!",
                    "Хо-хо, вот это чудо! Спасибо за подарок — спокойной вам ночи, Санта!",
                    "Простите за тревогу! Конечно, проходите — ёлочка вон там, печенье на столе!"
            };
            String[] enReplies = {
                    "Whoa, the real Santa! Sorry I didn't recognize you — help yourself to cookies!",
                    "Oh, happy holidays! Go right ahead and put the gifts under the tree!",
                    "What a miracle! Thank you for the present — safe travels, Santa!",
                    "So sorry for waking up on you! I'll pretend I never saw a thing!"
            };
            return pick(ru ? ruReplies : enReplies);
        }

        if (verdict == ExcuseVerdict.SKEPTICAL) {
            if (!ctx.wearingSantaDisguise() && mentionsSanta) {
                return ru ? "Санта? А почему ты без красного костюма?! Докажи, зачем пришёл!"
                        : "Santa? Then where's your red suit?! Explain yourself!";
            }
            if (!ctx.hasGiftEvidence() && mentionsHolidayOrGift) {
                return ru ? "Подарки? А где же они тогда? Покажи или объясни толком!"
                        : "Gifts? Where are they then? Show me or explain better!";
            }
            if (repeated) {
                return ru ? "Я уже слышал эту отмазку! Скажи что-нибудь поубедительнее!"
                        : "I've heard that exact excuse already! Try something more convincing!";
            }
            String[] ruSkeptical = {
                    "Хм, звучит подозрительно... Кто тебя послал и что у тебя в мешке?",
                    "Не очень убедительно. Так ты точно Санта, а не ночной воришка?",
                    "Ладно, дам тебе один шанс объяснить получше — откуда ты взялся?"
            };
            String[] enSkeptical = {
                    "Hmm, sounds sketchy... Who sent you and what's in your sack?",
                    "Not very convincing. Are you really Santa or just a midnight burglar?",
                    "Alright, one more chance — prove you're not here to steal!"
            };
            return pick(ru ? ruSkeptical : enSkeptical);
        }

        // REJECTED
        if (hostile) {
            return ru ? "Ах вот так значит?! ВОР! Железный голем, ВЫШВЫРНИ ЕГО!"
                    : "Oh really?! BURGLAR! Iron Golem, THROW THEM OUT!";
        }
        if (repeated) {
            return ru ? "Хватит повторять одно и то же! Это точно грабитель! Голем, фас!"
                    : "Stop repeating the same lie! Definitely a thief! Golem, get them!";
        }
        String[] ruRejected = {
                "Не верю ни единому слову! Тревога! Голем, выкинь этого самозванца!",
                "Сказки рассказываешь! Убирайся из моего дома! Голем, сюда!",
                "Ты никакой не Дед Мороз! Охрана, выпроводите незваного гостя!"
        };
        String[] enRejected = {
                "I don't buy a single word! Alarm! Golem, throw this impostor out!",
                "Stop lying! Get out of my house! Golem, right here!",
                "You're no Santa! Guard, escort this trespasser out!"
        };
        return pick(ru ? ruRejected : enRejected);
    }

    private String pick(String[] options) {
        return options[RANDOM.nextInt(options.length)];
    }
}
