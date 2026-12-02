
package com.mori.moamong.giftpackage.mapper;

import java.util.HashMap;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.mori.moamong.dto.GiftPackage;
import com.mori.moamong.dto.GiftPackageExtra;
import com.mori.moamong.dto.GiftPackageExtraOption;
import com.mori.moamong.dto.GiftPackageItem;
import com.mori.moamong.dto.GiftPackageItemOption;
import com.mori.moamong.dto.PackageImage;

@Mapper
public interface GiftPackageMapper {

	List<GiftPackage> selectPackageList(HashMap<String, Object> map);

	List<GiftPackage> selectPackageListByGrade(HashMap<String, Object> map);

	int selectPackageCountByGrade(HashMap<String, Object> map);

	GiftPackage selectPackageInfo(HashMap<String, Object> map);

	int updatePackageViewCount(HashMap<String, Object> map);

	List<GiftPackageItem> selectPackageItemList(HashMap<String, Object> map);

	List<GiftPackageItemOption> selectPackageItemOptionList(HashMap<String, Object> map);

	List<GiftPackageExtra> selectPackageExtraList(HashMap<String, Object> map);

	List<GiftPackageExtraOption> selectPackageExtraOptionList(HashMap<String, Object> map);

	List<HashMap<String, Object>> selectAdminPackageList(HashMap<String, Object> map);

	int selectAdminPackageCount(HashMap<String, Object> map);

	int insertPackage(HashMap<String, Object> map);

	int insertPackageItem(HashMap<String, Object> map);

	// 구성 상품 교체 옵션 등록
	int insertPackageItemOption(HashMap<String, Object> map);

	int insertPackageTarget(HashMap<String, Object> map);

	int insertPackagePurpose(HashMap<String, Object> map);

	int insertPackageExtra(HashMap<String, Object> map);

	int insertPackageExtraOption(HashMap<String, Object> map);

	int insertPackageImage(HashMap<String, Object> map);

	// 관리자 상세 조회
	List<HashMap<String, Object>> selectPackageTargetList(HashMap<String, Object> map);

	List<HashMap<String, Object>> selectPackagePurposeList(HashMap<String, Object> map);

	List<PackageImage> selectPackageImageList(HashMap<String, Object> map);

	// 패키지 기본 정보 수정
	int updatePackage(HashMap<String, Object> map);

	// 구성 상품 수정 및 삭제
	int updatePackageItem(HashMap<String, Object> map);

	int deletePackageItemOptionById(HashMap<String, Object> map);

	int deletePackageItemById(HashMap<String, Object> map);

	// 대상 및 목적 수정
	int deletePackageTarget(HashMap<String, Object> map);

	int deletePackagePurpose(HashMap<String, Object> map);

	// 추가 옵션 수정
	int deletePackageExtraOption(HashMap<String, Object> map);

	int deletePackageExtra(HashMap<String, Object> map);

	// 이미지 수정
	int updatePackageImageOrder(HashMap<String, Object> map);

	int deletePackageImageById(HashMap<String, Object> map);

	// 논리 삭제
	int deletePackage(HashMap<String, Object> map);

    // 전체보기
    List<GiftPackage> selectPackageListAll(HashMap<String, Object> map);

}
