package com.devpilot.Backend.Service.AI;

import java.util.List;

import com.devpilot.Backend.dtos.CitationDto;

public record RetrievedContext(List<CitationDto> citations,String contextText ) {
	
	
}
