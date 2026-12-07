package cn.nicomoe.aimer.config.gson.deserializer;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import lombok.RequiredArgsConstructor;

import java.lang.reflect.Type;
import java.time.LocalTime;
import java.util.Objects;

/**
 * {@link LocalTime} 的 Gson 反序列化器：ISO 文本（如 {@code 08:00}）转 {@code LocalTime}。
 */
@RequiredArgsConstructor
public class LocalTimeDeserializer implements JsonDeserializer<LocalTime> {

    @Override
    public LocalTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
        if (Objects.isNull(json) || json.isJsonNull()) {
            return null;
        }
        return LocalTime.parse(json.getAsString());
    }
}
