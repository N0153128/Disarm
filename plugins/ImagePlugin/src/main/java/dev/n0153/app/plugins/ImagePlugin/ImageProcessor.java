package dev.n0153.app.plugins.ImagePlugin;

import dev.n0153.app.core.GlobalConfig;
import dev.n0153.app.core.MediaContext;
import dev.n0153.app.core.MediaProcessor;
import dev.n0153.app.core.Utils;
import dev.n0153.app.core.exceptions.ImageProcessingException;
import dev.n0153.app.core.exceptions.MimeTypeDetectionException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.opencv.core.*;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import java.nio.file.Path;
import java.util.*;

/**
 * Re-encodes images with OpenCV. Decoding and re-encoding the pixels drops all metadata (EXIF, ICC
 * profiles, comments) and anything appended to the file. On the way the image is scaled down to the
 * configured maximum dimensions (or to a fixed size with {@code -fvs}), optionally watermarked with a
 * logo in one of the four corners, and saved to the output directory in its own format or the
 * configured output format.
 * <p>
 * Images and logos are held as OpenCV {@link Mat}s in the shared {@link ImageContext}.
 * @since 0.2
 */
public class ImageProcessor implements MediaProcessor<ImageConfig> {
    private final ImageConfig config;
    private final ImageContext context;
    private final GlobalConfig globalConfig;
    private static final Logger logger = LogManager.getLogger(ImageProcessor.class);

    /**
     * Creates a processor bound to the given config, context and global config.
     * @param config the Image plugin's config, supplying scaling, watermark and output settings
     * @param context the per-file context used to hold the image, logo, logo position and output titles
     * @param globalConfig the global config, supplying the output path and title mode
     * @since 0.2
     */
    public ImageProcessor (ImageConfig config, ImageContext context, GlobalConfig globalConfig) {
        this.config = config;
        this.context = context;
        this.globalConfig = globalConfig;
    }

    /**
     * Checks whether this processor was given a config and a context.
     * @return {@code true} if both are non-{@code null}
     * @since 0.2
     */
    public boolean checkMeta() {
        return this.config != null && this.context != null;
    }

    /**
     * Prepares the logo stored in the context for watermarking. Resizes it to exactly the configured
     * logo width and height, applies the configured transparency, and stores the result back in the
     * context. If {@code -kl} is set, the prepared logo is also saved to the output directory.
     * @since 0.1
     */
    public void scaleLogo() {
        logger.info("Scaling logo to w{}:h{}", config.getLogoMaxWidth(), config.getLogoMaxHeight());
        Mat destination = new Mat();
        Size newsize = new Size(config.getLogoMaxWidth(), config.getLogoMaxHeight());
        Imgproc.resize(context.getLogo(), destination, newsize);
        context.setLogo(alterLogoTransparency(destination, config.getTransparency()));
        if (config.isKeepLogo()) {
            Imgcodecs.imwrite(globalConfig.getGeneralOutputPath().resolve(context.getLogoTitle()).toString(), context.getLogo());
        }
//        destination.release();
        logger.info("Logo scaled successfully");
    }

    /**
     * Changes logo transparency in-place.
     * @param image OpenCV's image object, input logo image.
     * @param transparency New transparency value.
     * @return Mat object with altered alpha channel value.
     * @throws ImageProcessingException If fails to process logo image.
     * @since 0.1
     */
    public Mat alterLogoTransparency(Mat image, double transparency) {
        if (image == null) {
            throw new ImageProcessingException("Empty image was provided");
        }

        if (image.getClass() != Mat.class) {
            throw new ImageProcessingException("Invalid class was provided");
        }
        logger.info("Changing logo transparency to {}", transparency);
        List<Mat> channels = new ArrayList<>();
        try {
            Core.split(image, channels);
            if (channels.size() == 4) {
                Mat alpha = channels.get(3);
                alpha.convertTo(alpha, -1, transparency, 0);

                Core.merge(channels, image);
            }
            logger.info("Logo transparency changed successfully");
            return image;
        } finally {
            for (Mat channel : channels) {
                channel.release();
            }
        }
    }

    /**
     * Writes an image to the output directory under the image title stored in the context. When an
     * output format is configured, the title's extension is replaced with that format first, and the
     * new title is stored back in the context. Nothing is written in no-save mode ({@code -dsi}).
     * @param destination the image to write
     * @since 0.2
     */
    public void saveImage(Mat destination) {
        if (!config.getDontSaveImage()) {
            if (Objects.equals(config.getImageDefaultOutputTo(), "default")) {
                Imgcodecs.imwrite(globalConfig.getGeneralOutputPath().resolve(context.getImageTitle()).toString(), destination);
            } else {
                String baseTitle = context.getImageTitle().split("\\.")[0];
                context.setImageTitle(baseTitle+"."+config.getImageDefaultOutputTo());
                Imgcodecs.imwrite(globalConfig.getGeneralOutputPath().resolve(context.getImageTitle()).toString(), destination);
            }
        }
    }

    /**
     * Shrinks an image to fit a fixed size ({@code -fvs}), then saves it and stores it in the context.
     * Each dimension larger than the target is reduced to the target, without keeping the aspect ratio;
     * smaller images are left at their original size.
     * @param source the image to scale
     * @param x the target width, in pixels
     * @param y the target height, in pixels
     * @since 0.1
     */
    private void scaleImageToFixedValue(Mat source, int x, int y) {
        Mat destination = new Mat();
        if (source.width() > x || source.height() > y) {
            if (source.width() > x) {
                Size newSize = new Size(x, source.height());
                Imgproc.resize(source, destination, newSize);
            }
            if (source.height() > y) {
                Size newSize = new Size(destination.width(), y);
                Imgproc.resize(source, destination, newSize);
            }
        } else {
            source.copyTo(destination);
        }
        saveImage(destination);
        context.setImage(destination);
        destination.release();
    }

    /**
     * Scales image to specified size, preserves scale factor. Limited to image size dimensions from config.
     * Use fields of config.getImgMaxWidth() and config.getImgMaxHeight() to change image size
     * @param source OpenCV's image object.
     * @since 0.1
     */
    private void scaleImageToScaleFactor(Mat source) {
        Mat destination = new Mat();
        if (source.width() > config.getImgMaxWidth() || source.height() > config.getImgMaxHeight()) {
            double scaledWidth = (double) config.getImgMaxWidth() / source.width();
            double scaledHeight = (double) config.getImgMaxHeight() / source.height();
            double scale = Math.min(scaledWidth, scaledHeight);

            int newWidth = (int) (source.width() * scale);
            int newHeight = (int) (source.height() * scale);

            Size size = new Size(newWidth, newHeight);
            Imgproc.resize(source, destination, size);
            context.setImage(destination.clone());
            saveImage(destination);
        } else {
            context.setImage(source.clone());
            saveImage(context.getImage());
        }
        destination.release();
    }

    /**
     * Blends the logo stored in the context onto the image at the logo position stored in the context,
     * using the logo's alpha channel. Logos without an alpha channel are applied fully opaque. The image's
     * own alpha channel is preserved, and a logo that extends past the image edge is clipped. The result
     * is saved and stored back in the context.
     * @throws ImageProcessingException if the image or the logo is empty
     * @since 0.1
     */
    private void applyWatermark() {

        // check if an empty image is passed
        if (context.getLogo().empty() || context.getImage().empty()){
            logger.error("Empty file passed. Is Image empty - {}, is logo empty - {}",
                    context.getImage().empty(), context.getLogo().empty());
            throw new ImageProcessingException("Empty file passed");
        }
        logger.info("image channels: {}, logo channels: {}", context.getImage().channels(), context.getLogo().channels());
//        check - if logo has 4 channels. if not - add alpha channel and set to 255, if yes - clone logo
        Mat logoBGRA;
        if (context.getLogo().channels() == 3) {
            List<Mat> logoChannels = new ArrayList<>();
            Core.split(context.getLogo(), logoChannels);

            Mat alpha = Mat.ones(context.getLogo().size(), CvType.CV_8UC1);
            alpha.setTo(new Scalar(255)); // Full opacity
            logoChannels.add(alpha);

            logoBGRA = new Mat();
            Core.merge(logoChannels, logoBGRA);
            for (Mat channel : logoChannels) {
                channel.release();
            }
        } else {
            logoBGRA = context.getLogo().clone();
        }

        // normalize the base image to 3-channel BGR for blending, preserving its own alpha if present
        Mat srcImage = context.getImage();
        Mat imgBGR;
        Mat imgAlpha = null;
        boolean hadAlpha = false;

        if (srcImage.channels() == 4) {
            List<Mat> imgChannels = new ArrayList<>();
            Core.split(srcImage, imgChannels);
            imgAlpha = imgChannels.get(3).clone();
            imgBGR = new Mat();
            Core.merge(imgChannels.subList(0, 3), imgBGR);
            for (Mat channel: imgChannels) channel.release();
            hadAlpha = true;
        } else if (srcImage.channels() == 1) {
            imgBGR = new Mat();
            Imgproc.cvtColor(srcImage, imgBGR, Imgproc.COLOR_GRAY2BGR);
        } else {
            imgBGR = srcImage.clone();
        }

        int endX = Math.min(context.getImgX() + logoBGRA.cols(), context.getImage().cols());
        int endY = Math.min(context.getImgY() + logoBGRA.rows(), context.getImage().rows());
        int startX = Math.max(context.getImgX(), 0);
        int startY = Math.max(context.getImgY(), 0);

        if (startX >= endX || startY >= endY) {
            logoBGRA.release();
            imgBGR.release();
            if (imgAlpha != null) imgAlpha.release();
            return;
        }

        Rect roi = new Rect(startX, startY, endX - startX, endY - startY);
        Mat imageROI = new Mat(imgBGR, roi);


        int logoStartX = Math.max(0, -context.getImgX());
        int logoStartY = Math.max(0, -context.getImgY());

        Rect logoRect = new Rect(logoStartX, logoStartY,
                endX - startX, endY - startY);

        Mat logoROI = new Mat(logoBGRA, logoRect);
        List<Mat> logoChannels = new ArrayList<>();
        Core.split(logoROI, logoChannels);
        if (logoChannels.size() >= 4) {
            Mat alpha = logoChannels.get(3);

            Mat alphaFloat = new Mat();
            alpha.convertTo(alphaFloat, CvType.CV_32F, 1.0 / 255.0);

            Mat invAlphaFloat = new Mat();
            Core.subtract(Mat.ones(alphaFloat.size(), alphaFloat.type()), alphaFloat, invAlphaFloat);

            Mat alpha3 = new Mat();
            Core.merge(Arrays.asList(alphaFloat, alphaFloat, alphaFloat), alpha3);
            Mat invAlpha3 = new Mat();
            Core.merge(Arrays.asList(invAlphaFloat, invAlphaFloat, invAlphaFloat), invAlpha3);

            Mat logoGBR = new Mat();
            List<Mat> bgrChannels = logoChannels.subList(0, 3);
            Core.merge(bgrChannels, logoGBR);

            Mat logoGBRFloat = new Mat();
            logoGBR.convertTo(logoGBRFloat, CvType.CV_32F);
            Mat roiFloat = new Mat();
            imageROI.convertTo(roiFloat, CvType.CV_32F);

            Mat blended = new Mat();
            Core.multiply(logoGBRFloat, alpha3, logoGBRFloat);
            Core.multiply(roiFloat, invAlpha3, roiFloat);
            Core.add(logoGBRFloat, roiFloat, blended);

            blended.convertTo(blended, imageROI.type());
            blended.copyTo(imageROI);

            alphaFloat.release();
            invAlphaFloat.release();
            alpha3.release();
            invAlpha3.release();
            roiFloat.release();
            blended.release();
            logoGBR.release();
            logoGBRFloat.release();
        }

        Mat finalImage;
        if (hadAlpha) {
            List<Mat> outChannels = new ArrayList<>();
            Core.split(imgBGR, outChannels);
            outChannels.add(imgAlpha);
            finalImage = new Mat();
            Core.merge(outChannels, finalImage);
            for (Mat channel: outChannels) channel.release();
        } else {
            finalImage = imgBGR;
        }

        context.setImage(finalImage);
        saveImage(finalImage);

        if (hadAlpha) {
            imgBGR.release();
        }
        logoBGRA.release();
        imageROI.release();
        logoROI.release();
        for (Mat channel : logoChannels) {
            channel.release();
        }
    }

    /**
     * Shortcut method - applies watermark at the top left side of any given image
     * @since 0.1
     */
    private void applyWatermarkTopLeft() { //requires image as argument, must return image path
        logger.debug("Applying watermark at top left position");
        context.setImgX(0);
        context.setImgY(0);
        applyWatermark();
    }

    /**
     * Shortcut method - applies watermark at the top right side of any given image
     * @since 0.1
     */
    private void applyWatermarkTopRight() {
        logger.debug("Applying watermark at top right position");
        context.setImgX(context.getImage().width() - context.getLogo().width());
        context.setImgY(0);
        applyWatermark();
    }

    /**
     * Shortcut method - applies watermark at the bottom left side of any given image
     * @since 0.1
     */
    private void applyWatermarkBottomLeft() {
        logger.debug("Applying watermark at bottom left position");
        int imageY = context.getImage().height();
        int logoY = context.getLogo().height();
        context.setImgY(imageY - logoY);
        context.setImgX(0);
        applyWatermark();
    }

    /**
     * Shortcut method - applies watermark at the bottom right side of any given image
     * @since 0.1
     */
    private void applyWatermarkBottomRight() {
        logger.debug("Applying watermark at bottom right position");
        int imageX = context.getImage().width();
        int imageY = context.getImage().height();
        int logoX = context.getLogo().width();
        int logoY = context.getLogo().height();
        context.setImgX(imageX - logoX);
        context.setImgY(imageY - logoY);
        applyWatermark();
    }

    /**
     * Shortcut method - applies watermark at a random position of any given image.
     * Available presets: top-left, top-right, bottom-left, bottom-right
     * @since 0.1
     */
    private void applyWatermarkAtRandomPosition() {
        Map<Integer, Runnable> positionList = new HashMap<>();
        positionList.put(0, () -> applyWatermarkTopLeft());
        positionList.put(1, () -> applyWatermarkTopRight());
        positionList.put(2, () -> applyWatermarkBottomLeft());
        positionList.put(3, () -> applyWatermarkBottomRight());

        Random random = new Random();
        int rand = random.nextInt(4);
        positionList.get(rand).run();
    }

    /**
     * Applies the watermark at the given position: one of the four corners, or a random corner.
     * An unrecognised position is ignored and no watermark is applied.
     * @param position {@code "top-left"}, {@code "top-right"}, {@code "bottom-left"},
     *        {@code "bottom-right"} or {@code "random"}
     * @since 0.2
     */
    private void watermarkPositionHandler(String position) {
        switch (position) {
            case "random" -> applyWatermarkAtRandomPosition();
            case "top-left" -> applyWatermarkTopLeft();
            case "top-right" -> applyWatermarkTopRight();
            case "bottom-left" -> applyWatermarkBottomLeft();
            case "bottom-right" -> applyWatermarkBottomRight();
        }
    }

    /**
     * Disarms one image. Reads it with OpenCV, generates an output title, scales it (to the fixed size
     * if {@code -fvs} is set, otherwise to fit the maximum dimensions) and saves it. If a logo path is
     * configured, the logo is validated, read, scaled, made transparent and applied at the configured
     * position, and the watermarked image is saved over the first result.
     * @param osTargetPath path to the input image
     * @throws ImageProcessingException if no config and context are bound, the logo fails validation,
     *         or the input's MIME type can't be detected
     * @throws IllegalArgumentException if OpenCV can't decode the input (the decoded image is empty)
     * @since 0.2
     */
    @Override
    public void process(Path osTargetPath) {
        if (!checkMeta()) {
            throw new ImageProcessingException("Image Processor: meta is empty");
        }
        if (config.getFixedValueScaling().isEmpty()) {
            logger.info("current config width: {}, height: {}", config.getImgMaxWidth(), config.getImgMaxHeight());
        } else {
            logger.info("current config width and height overruled by fixed value scaling.") ;
        }
        try {
            context.setImage(Imgcodecs.imread(osTargetPath.toString(), Imgcodecs.IMREAD_UNCHANGED));
            context.setImageTitle(Utils.getTitle(
                    osTargetPath,
                    Utils.getMimeType(osTargetPath),
                    globalConfig.getRandomCharactersTitle())
            );
            if (!config.getFixedValueScaling().isEmpty()) {
                int fixedWidth = Integer.parseInt(config.getFixedValueScaling().split("x")[0]);
                int fixedHeight = Integer.parseInt(config.getFixedValueScaling().split("x")[1]);
                scaleImageToFixedValue(context.getImage(), fixedWidth, fixedHeight);
            } else {
                scaleImageToScaleFactor(context.getImage());
            }
            if (config.getPathToLogo() != null) {
                logger.info("logo present");
                ImageValidator validator = new ImageValidator();
                validator.createMeta(config, context);
                if (validator.validateLogo(config.getPathToLogo())) {
                    context.setLogo(Imgcodecs.imread(config.getPathToLogo().toString(), Imgcodecs.IMREAD_UNCHANGED));
                    context.setLogoTitle(Utils.getTitleForcedTagTimeStamp(
                            "logo",
                            Utils.getMimeFromSignature(config.getPathToLogo())));
                    scaleLogo();
                    watermarkPositionHandler(config.getLogoPosition());
                } else {
                    throw new ImageProcessingException("Failed to process logo");
                }

            }
        } catch (MimeTypeDetectionException e) {
            throw new ImageProcessingException("Failed to process image", osTargetPath, e);
        }
    }

    /**
     * Returns the context holding this processor's per-file state.
     * @return this processor's {@link ImageContext}
     * @since 0.2
     */
    @Override
    public MediaContext getContext() {
        return context;
    }
}
