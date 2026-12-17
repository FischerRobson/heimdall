package com.fischer.heimdall.download;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class FileDownload {
    private final String filename;
    private final Long size;
    private final StreamingOutput body;

    public Response toResponse() {
        Response.ResponseBuilder response = Response.ok(body)
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"");
        if (size != null) response.header("Content-Length", size);
        return response.build();
    }
}
