package com.DecodEat.domain.report.service;

import com.DecodEat.domain.products.entity.Product;
import com.DecodEat.domain.products.entity.ProductNutrition;
import com.DecodEat.domain.products.repository.ProductRepository;
import com.DecodEat.domain.report.converter.ReportConverter;
import com.DecodEat.domain.report.dto.request.ProductNutritionUpdateRequestDto;
import com.DecodEat.domain.report.dto.response.ReportResponseDto;
import com.DecodEat.domain.report.entity.*;
import com.DecodEat.domain.report.entity.ReportRecord;
import com.DecodEat.domain.report.repository.ImageReportRepository;
import com.DecodEat.domain.report.repository.NutritionReportRepository;
import com.DecodEat.domain.report.repository.ReportRecordRepository;
import com.DecodEat.domain.users.entity.User;
import com.DecodEat.global.apiPayload.code.status.ErrorStatus;
import com.DecodEat.global.aws.s3.AmazonS3Manager;
import com.DecodEat.global.exception.GeneralException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

import static com.DecodEat.global.apiPayload.code.status.ErrorStatus.*;

@Service
@RequiredArgsConstructor
@Transactional
public class ReportService {
    private final ProductRepository productRepository;
    private final NutritionReportRepository nutritionReportRepository;
    private final ImageReportRepository imageReportRepository;
    private final ReportRecordRepository reportRecordRepository;
    private final AmazonS3Manager amazonS3Manager;

    /**
     * ReportRecord ID로 신고 내역을 조회하거나 없으면 예외를 발생시킵니다.
     */
    private ReportRecord findReportRecordOrThrow(Long reportId) {
        return reportRecordRepository.findById(reportId)
                .orElseThrow(() -> new GeneralException(REPORT_NOT_FOUND));
    }

    /**
     * 신고가 처리 가능한 상태인지 확인합니다.
     */
    private void validateReportIsInProgress(ReportRecord reportRecord) {
        if (reportRecord.getReportStatus() != ReportStatus.IN_PROGRESS) {
            throw new GeneralException(ALREADY_PROCESSED_REPORT);
        }
    }

    public ReportResponseDto requestUpdateNutrition(User user, Long productId, ProductNutritionUpdateRequestDto requestDto){

        Product productProxy = productRepository.getReferenceById(productId); //SELECT 쿼리 없이 ID만 가진 프록시 객체를 가져옴

        nutritionReportRepository.save(ReportConverter.toNutritionReport(user.getId(), user.getNickname(), productProxy, requestDto));

        return ReportConverter.toReportResponseDto(productId,"상품 정보 업데이트 요청 완료");
    }

    public ReportResponseDto requestCheckImage(User user, Long productId, String imageUrl){

        Product productProxy = productRepository.getReferenceById(productId); //SELECT 쿼리 없이 ID만 가진 프록시 객체를 가져옴

        imageReportRepository.save(ReportConverter.toImageReport(user.getId(), user.getNickname(), productProxy, imageUrl));

        return ReportConverter.toReportResponseDto(productId,"상품 사진 확인 요청 완료");
    }

    // 신고 내역 전체 조회
    @Transactional(readOnly = true)
    public ReportResponseDto.ReportListResponseDTO getReports(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ReportRecord> reportPage = reportRecordRepository.findAllWithDetails(pageable);
        return ReportConverter.toReportListResponseDTO(reportPage);
    }

    /**
     * 단일 신고 내역 상세 조회
     * @param reportId 조회할 신고의 ID
     * @return 신고 상세 정보를 담은 DTO
     */
    @Transactional(readOnly = true)
    public ReportResponseDto.ReportListItemDTO getReportDetails(Long reportId) {

        // 1. ID로 신고 내역 조회
        ReportRecord reportRecord = reportRecordRepository.findByIdWithDetails(reportId)
                .orElseThrow(() -> new GeneralException(ErrorStatus.REPORT_NOT_FOUND));

        return ReportConverter.toReportListItemDTO(reportRecord);
    }

    /**
     * 상품 수정 신고 요청 거절
     * @param reportId 거절할 신고의 ID
     * @return 처리 결과를 담은 DTO
     */
    public ReportResponseDto rejectReport(Long reportId){
        // 1. ID로 신고 내역 조회
        ReportRecord reportRecord = findReportRecordOrThrow(reportId);

        // 2. 이미 처리된 내역인지 확인
        validateReportIsInProgress(reportRecord);

        // 3. reportstatus 상태를 rejected로 변경
        reportRecord.setReportStatus(ReportStatus.REJECTED);

        // 3. DTO 반환
        return ReportConverter.toReportResponseDto(reportRecord.getProduct().getProductId(), "신고 요청이 거절 처리되었습니다.");
    }


    /**
     * 상품 수정 신고 요청 수락
     * @param reportId 수락할 신고의 ID
     * @return 처리 결과를 담은 DTO
     */
    public ReportResponseDto acceptReport(Long reportId, MultipartFile newImageUrl){
        // 1. ID로 신고 내역 조회
        ReportRecord reportRecord = findReportRecordOrThrow(reportId);

        // 2. 이미 처리된 내역인지 확인
        validateReportIsInProgress(reportRecord);

        Product product = reportRecord.getProduct();

        // 3. 신고 유형에 따른 로직 분기
        processReportByType(reportRecord, product, newImageUrl);

        // 4. reportstatus 상태를 accepted 변경
        reportRecord.setReportStatus(ReportStatus.ACCEPTED);

        // 5. DTO 반환
        return ReportConverter.toReportResponseDto(product.getProductId(), "신고 요청이 수락 처리되었습니다.");
    }

    /**
     * 신고 유형에 따라 적절한 처리를 수행합니다.
     */
    private void processReportByType(ReportRecord reportRecord, Product product, MultipartFile newImageUrl) {
        if (reportRecord instanceof NutritionReport) {
            processNutritionReport(product, (NutritionReport) reportRecord);
        } else if (reportRecord instanceof ImageReport) {
            processImageReport(product, newImageUrl);
        }
    }

    /**
     * 영양 정보 신고를 처리합니다.
     */
    private void processNutritionReport(Product product, NutritionReport nutritionReport) {
        ProductNutrition productNutrition = product.getProductNutrition();
        productNutrition.updateFromReport(nutritionReport);
    }

    /**
     * 이미지 신고를 처리합니다.
     */
    private void processImageReport(Product product, MultipartFile newImageUrl) {
        String oldImageUrl = product.getProductImage();

        // 새로운 이미지 업로드 또는 삭제
        updateProductImage(product, newImageUrl);

        // 기존 이미지 삭제
        deleteOldImageIfExists(oldImageUrl);
    }

    /**
     * 상품 이미지를 업데이트합니다.
     */
    private void updateProductImage(Product product, MultipartFile newImageUrl) {
        if (newImageUrl != null && !newImageUrl.isEmpty()) {
            String imageKey = "products/" + UUID.randomUUID() + "_" + newImageUrl.getOriginalFilename();
            String uploadedImageUrl = amazonS3Manager.uploadFile(imageKey, newImageUrl);
            product.updateProductImage(uploadedImageUrl);
        } else {
            // 새로운 이미지가 없는 경우 이미지 삭제 -> null로 처리
            product.updateProductImage(null);
        }
    }

    /**
     * 기존 이미지가 존재하면 S3에서 삭제합니다.
     */
    private void deleteOldImageIfExists(String oldImageUrl) {
        if (oldImageUrl != null && !oldImageUrl.isEmpty()) {
            String oldImageKey = amazonS3Manager.getKeyFromUrl(oldImageUrl);
            amazonS3Manager.deleteFile(oldImageKey);
        }
    }
}
