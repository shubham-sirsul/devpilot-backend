package com.devpilot.Backend.Service.indexing;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devpilot.Backend.Exceptions.BadRequestException;
import com.devpilot.Backend.Exceptions.NotFoundException;
import com.devpilot.Backend.Models.IndexStatus;
import com.devpilot.Backend.Models.Repository;
import com.devpilot.Backend.Repositary.RepoRepositary;
import com.devpilot.Backend.Service.UserService;
import com.devpilot.Backend.Service.AI.RagSettings;
import com.devpilot.Backend.Service.GIthub.GithubAPiClient;
import com.devpilot.Backend.Service.GIthub.GithubRateLimiter;
import org.springframework.ai.vectorstore.VectorStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Service
@RequiredArgsConstructor
@Slf4j
public class IndexingService {
	
	private  static int PROGRESS_EVERY_N_FILES = 5;
	private final EmbeddingBatcher embeddingBatcher;
	private final GeminiEmbeddingRateLimiter geminiEmbeddingRateLimiter;
	
	private final RepoRepositary repoRepository; // to do data base oprations 
	private final UserService userService;
	private final GithubAPiClient gitHubApiClient;
	private final CodeFileFilter fileFilter;
	private final CodeChunkar codeChunker;
	private final GithubRateLimiter rateLimiter;
	private final VectorStore vectorStore;
	
	@Value("${app.indexing.max-file-bytes:102400}")
	private long maxFileBytes;
	
	public Repository startIndexing(UUID repoID, UUID userId) {
		Repository repo  = repoRepository.findByIdAndUserId(repoID, userId)
							.orElseThrow(()-> new NotFoundException("Repositary Not Found"));
		
		if(repo.getIndexStatus()== IndexStatus.INDEXING) {
			throw new BadRequestException("repositary already being indexed");
		}
			repo.setIndexStatus (IndexStatus.INDEXING);
			repo.setProcessedFiles(0);
			repo.setTotalFiles(0);
			repo.setChunkCount (0);
			repo.setIndexedAt(Instant.now());
			repo.setErrorMessage (null);
			repo.setUpdatedAt (Instant.now());
			return repoRepository.save(repo);
		}
	
	
	@Async("indexingExecutor")
	public void indexAsync (UUID repoId, UUID userId) {
		
		try {
			doIndex(repoId, userId);
		} catch (Exception ex) {
			log.error("Indexing failed for repo {}", repoId, ex);
			markFailed(repoId, ex.getMessage());
		}

	}
	
	 private void doIndex(UUID repoId, UUID userId) {
	        Repository repo = repoRepository.findById(repoId)
	                .orElseThrow(() -> new NotFoundException("Repository not found"));
	        String token = userService.decryptAccessToken(userService.requiredById(userId));

	        deleteExistingVectors(repoId.toString());

	        Map<String, Object> tree = gitHubApiClient.getRepoTree(
	                token, repo.getOwner(), repo.getName(), repo.getDefaultBranch());
	        List<String> filePaths = listIndexableFiles(tree);

	        updateProgress(repoId, filePaths.size(), 0, 0, IndexStatus.INDEXING, null);

	        List<Document> batch = new ArrayList<>();
	        int processed = 0;
	        int totalChunks = 0;

	        for (String path : filePaths) {
	            try {
	                String content = gitHubApiClient.getFileContent(
	                        token, repo.getOwner(), repo.getName(), path);
	                List<Document> chunks = codeChunker.chunkFile(repoId.toString(), path, content);
	                batch.addAll(chunks);
	                totalChunks += chunks.size();
	                if (batch.size() >= 32) {

	                    for (List<Document> embeddingBatch :
	                            embeddingBatcher.createBatches(batch)) {

	                        int estimatedTokens =
	                                embeddingBatcher.estimateBatchTokens(embeddingBatch);

	                        geminiEmbeddingRateLimiter.acquire(estimatedTokens);

	                        vectorStore.add(embeddingBatch);
	                    }

	                    batch.clear();
	                }
	            } catch (Exception ex) {
	                log.warn("Skipping file {} in {}: {}", path, repo.getFullName(), ex.getMessage());
	            }

	            processed++;
	            if (processed % PROGRESS_EVERY_N_FILES == 0 || processed == filePaths.size()) {
	                updateProgress(repoId, filePaths.size(), processed, totalChunks, IndexStatus.INDEXING, null);
	            }
	            rateLimiter.pause();
	        }

	        if (!batch.isEmpty()) {

	            for (List<Document> embeddingBatch :
	                    embeddingBatcher.createBatches(batch)) {

	                int estimatedTokens =
	                        embeddingBatcher.estimateBatchTokens(embeddingBatch);

	                geminiEmbeddingRateLimiter.acquire(estimatedTokens);

	                vectorStore.add(embeddingBatch);
	            }
	        }

	        markReady(repoId, filePaths.size(), processed, totalChunks, repo.getFullName());
	    }


	       @SuppressWarnings("unchecked")
	    private List<String> listIndexableFiles(Map<String, Object> tree) {
	        if (tree == null || tree.get("tree") == null) {
	            return List.of();
	        }

	        List<Map<String, Object>> entries = (List<Map<String, Object>>) tree.get("tree");
	        return entries.stream()
	                .filter(entry -> "blob".equals(String.valueOf(entry.get("type"))))
	                .filter(entry -> {
	                    String path = String.valueOf(entry.get("path"));
	                    long size = entry.get("size") instanceof Number n ? n.longValue() : 0L;
	                    return fileFilter.isEligible(path, size, maxFileBytes);
	                })
	                .map(entry -> String.valueOf(entry.get("path")))
	                .toList();
	    }

	     private void deleteExistingVectors(String repoId) {
	        try {
	            var filter = new FilterExpressionBuilder().eq(RagSettings.METADATA_REPO_ID, repoId).build();
	            vectorStore.delete(filter);
	        } catch (Exception ex) {
	            log.warn("Could not delete existing vectors for repo {}: {}", repoId, ex.getMessage());
	        }
	    };

	      @Transactional
	    protected void updateProgress(
	            UUID repoId,
	            int total,
	            int processed,
	            int chunks,
	            IndexStatus status,
	            String error) {
	        repoRepository.findById(repoId).ifPresent(repo -> {
	            repo.setTotalFiles(total);
	            repo.setProcessedFiles(processed);
	            repo.setChunkCount(chunks);
	            repo.setIndexStatus(status);
	            repo.setErrorMessage(error);
	            repo.setUpdatedAt(Instant.now());
	            repoRepository.save(repo);
	        });
	    }

	      @Transactional
	    protected void markReady(UUID repoId, int totalFiles, int processedFiles, int totalChunks, String fullName) {
	        repoRepository.findById(repoId).ifPresent(repo -> {
	            repo.setIndexStatus(IndexStatus.READY);
	            repo.setTotalFiles(totalFiles);
	            repo.setProcessedFiles(processedFiles);
	            repo.setChunkCount(totalChunks);
	            repo.setIndexedAt(Instant.now());
	            repo.setErrorMessage(null);
	            repo.setUpdatedAt(Instant.now());
	            repoRepository.save(repo);
	        });
	        log.info("Indexed {} files ({} chunks) for {}", processedFiles, totalChunks, fullName);
	    }

	     @Transactional
	    protected void markFailed(UUID repoId, String message) {
	        repoRepository.findById(repoId).ifPresent(repo -> {
	            repo.setIndexStatus(IndexStatus.FAILED);
	            repo.setErrorMessage(message != null && message.length() > 2000
	                    ? message.substring(0, 2000)
	                    : message);
	            repo.setUpdatedAt(Instant.now());
	            repoRepository.save(repo);
	        });
	    }

	
}
