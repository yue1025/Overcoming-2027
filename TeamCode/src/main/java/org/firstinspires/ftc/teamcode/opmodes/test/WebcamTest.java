package org.firstinspires.ftc.teamcode.opmodes.test;

import android.util.Size;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.Constants.VisionConstants;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagPoseFtc;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;
import org.firstinspires.ftc.vision.apriltag.AprilTagSingleDetection;

import java.util.List;

@TeleOp(name = "Webcam Test", group = "Test")
public class WebcamTest extends LinearOpMode {
    @Override
    public void runOpMode() {
        AprilTagProcessor aprilTag = new AprilTagProcessor.Builder()
                .setOutputUnits(DistanceUnit.INCH, AngleUnit.DEGREES)
                .build();

        VisionPortal portal = new VisionPortal.Builder()
                .setCamera(hardwareMap.get(WebcamName.class, VisionConstants.webcamName))
                .setCameraResolution(new Size(VisionConstants.cameraWidth, VisionConstants.cameraHeight))
                .addProcessor(aprilTag)
                .build();

        double minRange = Double.MAX_VALUE;
        double maxRange = 0;
        double minElevation = Double.MAX_VALUE;
        double maxElevation = -Double.MAX_VALUE;
        ElapsedTime sinceSeen = new ElapsedTime();
        boolean seenAny = false;

        while (opModeInInit()) {
            telemetry.addData("相機狀態", portal.getCameraState());
            telemetry.addLine("等相機狀態變成 STREAMING 再按 START");
            telemetry.addLine("Driver Hub 右上角 ⋮ → Camera Stream 可以看畫面");
            telemetry.update();
        }

        while (opModeIsActive()) {
            if (gamepad1.aWasPressed()) {
                minRange = Double.MAX_VALUE;
                maxRange = 0;
                minElevation = Double.MAX_VALUE;
                maxElevation = -Double.MAX_VALUE;
                seenAny = false;
            }

            List<AprilTagDetection> detections = aprilTag.getDetections();

            telemetry.addData("相機 / FPS", "%s / %.0f", portal.getCameraState(), portal.getFps());
            telemetry.addData("偵測數量", detections.size());

            for (AprilTagDetection d : detections) {
                String name;
                if (d instanceof AprilTagClusterDetection) {
                    AprilTagClusterDetection cluster = (AprilTagClusterDetection) d;
                    name = String.format("%s（找到 %d%%）", cluster.metadata.name, cluster.percentClusterFound);
                } else {
                    AprilTagSingleDetection single = (AprilTagSingleDetection) d;
                    if (single.metadata == null) {
                        telemetry.addData("ID " + single.id, "不在 tag 資料庫，中心 (%.0f, %.0f) px",
                                single.center.x, single.center.y);
                        continue;
                    }
                    name = "ID " + single.id + " " + single.metadata.name;
                }

                AprilTagPoseFtc p = d.ftcPose;
                telemetry.addLine("── " + name);
                telemetry.addData("  距離 / 左右 / 上下", "%.1f in / %.1f° / %.1f°", p.range, p.bearing, p.elevation);
                telemetry.addData("  X / Y / Z", "%.1f / %.1f / %.1f in", p.x, p.y, p.z);
                telemetry.addData("  Yaw / Pitch / Roll", "%.1f° / %.1f° / %.1f°", p.yaw, p.pitch, p.roll);

                minRange = Math.min(minRange, p.range);
                maxRange = Math.max(maxRange, p.range);
                minElevation = Math.min(minElevation, p.elevation);
                maxElevation = Math.max(maxElevation, p.elevation);
                seenAny = true;
                sinceSeen.reset();
            }

            telemetry.addLine();
            if (seenAny) {
                telemetry.addData("看過的距離範圍", "%.1f ~ %.1f in", minRange, maxRange);
                telemetry.addData("看過的上下角範圍", "%.1f° ~ %.1f°", minElevation, maxElevation);
                telemetry.addData("上次看到 tag", "%.1f 秒前", sinceSeen.seconds());
            } else {
                telemetry.addData("看過的距離範圍", "還沒看到 tag");
            }
            telemetry.addLine("A = 清除範圍紀錄");
            telemetry.update();
        }

        portal.close();
    }
}
