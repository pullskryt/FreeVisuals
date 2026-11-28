package dev.freevisuals.client.online;
import java.util.function.*;import java.util.Locale;
/** Reserved client prefix. A failed/absent room must never fall back to Minecraft chat. */
public final class RoomChat {
 public static boolean reserved(String text){String value=text.stripLeading();return value.length()>=7&&value.regionMatches(true,0,"!fvroom",0,7)&&(value.length()==7||Character.isWhitespace(value.charAt(7)));}
 public static boolean route(String text,BooleanSupplier connected,Predicate<String> sender,Consumer<String> notice){if(!reserved(text))return false;String message=text.stripLeading().substring(7).strip();if(message.isEmpty()){notice.accept("Напиши: !fvroom текст");return true;}if(message.length()>256){notice.accept("Сообщение комнаты — до 256 символов");return true;}if(!connected.getAsBoolean()){notice.accept("Сначала войди в комнату");return true;}try{if(!sender.test(message))notice.accept("Не удалось отправить · повтори через секунду");}catch(RuntimeException failure){notice.accept("Сообщение не отправлено · проверь подключение");}return true;}
 private RoomChat(){}
}
