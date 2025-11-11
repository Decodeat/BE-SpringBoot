package com.DecodEat.domain.report.converter;

import com.DecodEat.domain.products.entity.Product;
import com.DecodEat.domain.products.entity.ProductInfoImage;
import com.DecodEat.domain.products.entity.ProductNutrition;
import com.DecodEat.domain.report.dto.request.ProductNutritionUpdateRequestDto;
import com.DecodEat.domain.report.dto.response.ReportResponseDto;
import com.DecodEat.domain.report.entity.ImageReport;
import com.DecodEat.domain.report.entity.NutritionReport;
import com.DecodEat.domain.report.entity.ReportRecord;
import com.DecodEat.domain.report.entity.ReportStatus;
import com.DecodEat.domain.users.entity.User;
import com.DecodEat.global.util.NutritionMapper;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.stream.Collectors;

public class ReportConverter {
    public static ReportResponseDto toReportResponseDto(Long productId, String type){
        return ReportResponseDto.builder()
                .productId(productId)
                .reportContent(type)
                .build();
    }

    public static NutritionReport toNutritionReport(Long reporterId, String nickname, Product product,ProductNutritionUpdateRequestDto requestDto){
        NutritionReport.NutritionReportBuilder builder = NutritionReport.builder()
                .product(product)
                .reporterId(reporterId)
                .nickname(nickname)
                .reportStatus(ReportStatus.IN_PROGRESS);

        // NutritionMapper를 사용하여 영양소 필드 설정
        return NutritionMapper.applyNutritionFields(builder, requestDto).build();
    }

    public static ImageReport toImageReport(Long reporterId, String nickname, Product product, String imageUrl){
        return ImageReport.builder()
                .product(product)
                .reporterId(reporterId)
                .nickname(nickname)
                .reportStatus(ReportStatus.IN_PROGRESS)
                .imageUrl(imageUrl)
                .build();
    }

    // 영양 정보 신고 내용 매핑
    public static ReportResponseDto.ReportedNutritionInfo toReportedNutritionInfo(NutritionReport nutritionReport){
        // NutritionMapper를 사용하여 영양소 필드 설정
        return NutritionMapper.applyNutritionFields(
                ReportResponseDto.ReportedNutritionInfo.builder(),
                nutritionReport
        ).build();
    }

    public static ReportResponseDto.SimpleProductInfoDTO toSimpleProductInfoDTO(Product product) {
        List<String> infoImageUrls = product.getInfoImages().stream()
                .map(ProductInfoImage::getImageUrl)
                .collect(Collectors.toList());

        return ReportResponseDto.SimpleProductInfoDTO.builder()
                .productId(product.getProductId())
                .productName(product.getProductName())
                .manufacturer(product.getManufacturer())
                .productImage(product.getProductImage())
                .infoImageUrls(infoImageUrls)
                .build();
    }
    public static ReportResponseDto.ProductNutritionInfoDTO toProductNutritionInfoDTO(ProductNutrition nutrition) {
        // NutritionMapper를 사용하여 영양소 필드 설정
        return NutritionMapper.applyNutritionFields(
                ReportResponseDto.ProductNutritionInfoDTO.builder(),
                nutrition
        ).build();
    }

    public static ReportResponseDto.ReportListItemDTO toReportListItemDTO(ReportRecord reportRecord){

        Product product = reportRecord.getProduct();
        ProductNutrition currentNutrition = product.getProductNutrition();

        ReportResponseDto.ReportListItemDTO.ReportListItemDTOBuilder builder = ReportResponseDto.ReportListItemDTO.builder()
                .reportId(reportRecord.getId())
                .reporterId(reportRecord.getReporterId())
                .nickname(reportRecord.getNickname())
                .productInfo(toSimpleProductInfoDTO(product))
                .currentNutritionInfo(toProductNutritionInfoDTO(currentNutrition))
                .reportStatus(reportRecord.getReportStatus())
                .createdAt(reportRecord.getCreatedAt());

        // 영양정보 관련인지 이미지 관련인지 구분
        if(reportRecord instanceof NutritionReport){
            NutritionReport nutritionReport = (NutritionReport) reportRecord;
            builder.reportType("NUTRITION_UPDATE")
                    .nutritionRequestInfo(toReportedNutritionInfo(nutritionReport));

        } else if (reportRecord instanceof ImageReport) {
            ImageReport imageReport = (ImageReport) reportRecord;
            builder.reportType("INAPPROPRIATE_IMAGE")
                    .imageUrl(imageReport.getImageUrl());
        }

        return builder.build();
    }
    public static ReportResponseDto.ReportListResponseDTO toReportListResponseDTO(Page<ReportRecord> reportPage) {
        return ReportResponseDto.ReportListResponseDTO.builder()
                // 1. 신고 목록 변환
                .reportList(reportPage.getContent().stream()
                        .map(ReportConverter::toReportListItemDTO)
                        .collect(Collectors.toList()))
                // 2. 페이징 정보 매핑
                .totalPage(reportPage.getTotalPages())
                .totalElements(reportPage.getTotalElements())
                .isFirst(reportPage.isFirst())
                .isLast(reportPage.isLast())
                .build();
    }
}
