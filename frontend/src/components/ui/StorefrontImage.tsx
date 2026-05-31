'use client';

import Image, { type ImageProps } from 'next/image';
import {
  resolveNextImageSrc,
  shouldUnoptimizeNextImage,
  type ResolveNextImageOptions,
} from '@/lib/mediaUrl';

type StorefrontImageProps = Omit<ImageProps, 'src'> & {
  src?: string | null;
  resolveOptions?: ResolveNextImageOptions;
};

/**
 * next/image wrapper that normalizes backend media paths before render.
 */
export default function StorefrontImage({
  src,
  resolveOptions,
  unoptimized,
  alt = '',
  ...props
}: StorefrontImageProps) {
  const resolved = resolveNextImageSrc(src, resolveOptions);
  const skipOptimization = unoptimized ?? shouldUnoptimizeNextImage(resolved);

  return (
    <Image
      src={resolved}
      alt={alt}
      unoptimized={skipOptimization}
      {...props}
    />
  );
}
