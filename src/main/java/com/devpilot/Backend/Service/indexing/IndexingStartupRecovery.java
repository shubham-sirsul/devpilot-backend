
package com.devpilot.Backend.Service.indexing;

import java.time.Instant;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.devpilot.Backend.Models.IndexStatus;
import com.devpilot.Backend.Models.Repository;
import com.devpilot.Backend.Repositary.RepoRepositary;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class IndexingStartupRecovery implements ApplicationRunner {

    private final RepoRepositary repoRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        List<Repository> interruptedRepos =
                repoRepository.findAllByIndexStatus(IndexStatus.INDEXING);

        if (interruptedRepos.isEmpty()) {
            log.info("No interrupted indexing jobs found.");
            return;
        }

        for (Repository repo : interruptedRepos) {
            repo.setIndexStatus(IndexStatus.FAILED);
            repo.setErrorMessage(
                    "Indexing interrupted because the application stopped. Please retry."
            );
            repo.setUpdatedAt(Instant.now());
        }

        repoRepository.saveAll(interruptedRepos);

        log.warn("Recovered {} interrupted indexing jobs.",
                interruptedRepos.size());
    }
}
