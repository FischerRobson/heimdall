package com.fischer.heimdall.events;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Path("/heimdall/api/events")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class EventsResource {

    private final EventLog events;

    @GET
    public List<HeimdallEvent> list(@QueryParam("since") @DefaultValue("0") long since) {
        return events.since(since);
    }
}
