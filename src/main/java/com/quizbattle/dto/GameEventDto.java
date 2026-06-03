package com.quizbattle.dto;

/**
 * Generic game event wrapper broadcast over STOMP to /topic/room/{roomId}.
 * The 'payload' field can be any object (serialized to JSON by Jackson).
 */
public class GameEventDto {

    public enum EventType {
        GAME_STARTING,   // { countdown, players, botCount }
        QUESTION,        // QuestionDto + metadata
        ANSWER_RESULT,   // { correctAnswer, playerResults }
        PLAYER_ELIMINATED,
        GAME_OVER        // { winner, rankings }
    }

    private EventType type;
    private Object payload;

    public GameEventDto() {}

    public GameEventDto(EventType type, Object payload) {
        this.type    = type;
        this.payload = payload;
    }

    public EventType getType()            { return type; }
    public void setType(EventType type)   { this.type = type; }
    public Object getPayload()            { return payload; }
    public void setPayload(Object payload){ this.payload = payload; }
}
