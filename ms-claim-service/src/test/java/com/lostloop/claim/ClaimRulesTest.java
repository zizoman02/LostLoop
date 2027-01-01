package com.lostloop.claim;
import java.util.*;
import com.lostloop.claim.service.*;
import com.lostloop.claim.client.DeclarationClient.DeclarationView;
import com.lostloop.claim.entity.Claim;
import com.lostloop.claim.repository.ClaimRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class) class ClaimRulesTest {
    @Mock ClaimRepository repository;
    @Mock DeclarationDependency declarations;
    @InjectMocks ClaimService service;
    @BeforeEach void actor(){SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
        Jwt.withTokenValue("unit-test").header("alg","RS256").claim("uid",101).build(),List.of(new SimpleGrantedAuthority("ROLE_ETUDIANT"))));}
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    @Test void rejectsMissingProofBeforeAnyRemoteCall(){
        var error=assertThrows(ResponseStatusException.class,()->service.create(1,2," "));
        assertEquals(400,error.getStatusCode().value());verifyNoInteractions(declarations,repository);
    }
    @Test void foreignClaimNeverExposesProof(){
        var claim=new Claim();claim.setDemandeurId(102L);claim.setProof("CONFIDENTIEL");
        when(repository.findById(1L)).thenReturn(Optional.of(claim));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.get(1)).getStatusCode().value());
    }
    @Test void outageNeverCreatesClaim(){
        when(declarations.get(1)).thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        assertEquals(503,assertThrows(ResponseStatusException.class,()->service.create(1,2,"preuve")).getStatusCode().value());
        verifyNoInteractions(repository);
    }
    @Test void otherStudentsLostObjectCannotBeClaimed(){
        when(declarations.get(1)).thenReturn(new DeclarationView(1L,102L,"PERDU","OUVERT"));
        when(declarations.get(2)).thenReturn(new DeclarationView(2L,103L,"TROUVE","OUVERT"));
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.create(1,2,"preuve")).getStatusCode().value());
        verifyNoInteractions(repository);
    }
}
