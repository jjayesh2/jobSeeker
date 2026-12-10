package com.jobconnect.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CandidateProfileServiceTest {

    @Test
    void parseSkillsCsvDeduplicatesCaseInsensitivelyAndTrims() {
        List<String> parsed = CandidateProfileService.parseSkillsCsv(" Java , MySQL, java,  , Servlets & JSP , mysql ");
        assertEquals(List.of("Java", "MySQL", "Servlets & JSP"), parsed);
    }
}
